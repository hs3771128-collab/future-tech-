package com.futuretech.auth.application;

import com.futuretech.auth.application.oauth.OAuthUserInfo;
import com.futuretech.auth.application.oauth.OAuthUserInfoFactory;
import com.futuretech.auth.domain.OAuthProvider;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.domain.UserOAuthAccount;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.auth.infrastructure.persistence.UserOAuthAccountRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.infrastructure.config.AuthorityMapper;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private static final Logger log = LoggerFactory.getLogger(CustomOAuth2UserService.class);

    private final UserRepository userRepository;
    private final UserOAuthAccountRepository userOAuthAccountRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthorityMapper authorityMapper;

    public CustomOAuth2UserService(UserRepository userRepository,
                                    UserOAuthAccountRepository userOAuthAccountRepository,
                                    RoleRepository roleRepository,
                                    PasswordEncoder passwordEncoder,
                                    AuthorityMapper authorityMapper) {
        this.userRepository = userRepository;
        this.userOAuthAccountRepository = userOAuthAccountRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authorityMapper = authorityMapper;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        try {
            return doLoadUser(userRequest);
        } catch (Exception e) {
            log.error("OAuth2 login failed: {}", e.getMessage(), e);
            throw e instanceof OAuth2AuthenticationException oae ? oae
                    : new OAuth2AuthenticationException("OAuth2 login failed: " + e.getMessage());
        }
    }

    private OAuth2User doLoadUser(OAuth2UserRequest userRequest) {
        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        OAuth2User oAuth2User = super.loadUser(userRequest);
        Map<String, Object> attributes = oAuth2User.getAttributes();

        String userNameAttributeName = userRequest.getClientRegistration()
                .getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName();

        OAuthUserInfo userInfo = OAuthUserInfoFactory.getOAuthUserInfo(registrationId, attributes);
        OAuthProvider provider = userInfo.getProvider();

        if (userInfo.getProviderUserId() == null || userInfo.getProviderUserId().isBlank()) {
            throw new OAuth2AuthenticationException(
                    provider.getRegistrationId() + " user ID not provided");
        }

        User user = attemptAccountLinking(provider, userInfo.getProviderUserId())
                .orElseGet(() -> findOrCreateUser(provider, userInfo));

        if (!user.isEnabled() || user.isAccountLocked()) {
            throw new OAuth2AuthenticationException("User account is disabled");
        }

        Map<String, Object> enrichedAttributes = new HashMap<>(attributes);
        enrichedAttributes.put("email", user.getEmail());
        enrichedAttributes.put("user_id", user.getId().toString());

        Collection<org.springframework.security.core.authority.SimpleGrantedAuthority> fullAuthorities =
                authorityMapper.getAuthorities(user.getRoles());

        return new DefaultOAuth2User(
                fullAuthorities,
                enrichedAttributes,
                userNameAttributeName
        );
    }

    private Optional<User> attemptAccountLinking(OAuthProvider provider, String providerUserId) {
        ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attr == null) return Optional.empty();

        HttpSession session = attr.getRequest().getSession(false);
        if (session == null) return Optional.empty();

        Object raw = session.getAttribute("OAUTH_LINK_USER_ID");
        if (raw == null) return Optional.empty();

        session.removeAttribute("OAUTH_LINK_USER_ID");

        UUID linkUserId;
        try {
            linkUserId = (UUID) raw;
        } catch (ClassCastException e) {
            log.warn("Ignoring invalid link session attribute for provider '{}'", provider);
            return Optional.empty();
        }

        User linkTarget = userRepository.findById(linkUserId).orElse(null);
        if (linkTarget == null) {
            log.warn("Ignoring stale link request for provider '{}' — user not found", provider);
            return Optional.empty();
        }

        Optional<UserOAuthAccount> existing = userOAuthAccountRepository
                .findByProviderAndProviderUserId(provider, providerUserId);
        if (existing.isPresent() && !existing.get().getUser().getId().equals(linkUserId)) {
            throw new OAuth2AuthenticationException(
                    provider.getRegistrationId() + " account '" + providerUserId
                    + "' is already linked to another user");
        }

        if (existing.isEmpty()) {
            UserOAuthAccount account = UserOAuthAccount.builder()
                    .user(linkTarget)
                    .provider(provider)
                    .providerUserId(providerUserId)
                    .build();
            userOAuthAccountRepository.save(account);
            log.info("Linked {} account '{}' to user: {} ({})",
                    provider, providerUserId, linkTarget.getUsername(), linkTarget.getEmail());
        }

        return Optional.of(linkTarget);
    }

    private User findOrCreateUser(OAuthProvider provider, OAuthUserInfo userInfo) {
        String providerUserId = userInfo.getProviderUserId();

        Optional<UserOAuthAccount> byAccount = userOAuthAccountRepository
                .findByProviderAndProviderUserId(provider, providerUserId);
        if (byAccount.isPresent()) {
            User existing = byAccount.get().getUser();
            log.info("Found user by {} account '{}': {}", provider, providerUserId, existing.getEmail());

            if (existing.getRoles() == null || existing.getRoles().isEmpty()) {
                log.warn("User {} has no roles, assigning default STUDENT role", existing.getEmail());
                Role defaultRole = roleRepository.findByNameIgnoreCase("STUDENT")
                        .orElseThrow(() -> new RuntimeException("Default role STUDENT not found"));
                existing.getRoles().add(defaultRole);
                return userRepository.save(existing);
            }
            return existing;
        }

        String resolvedEmail = resolveEmail(provider, userInfo);

        Optional<User> byEmail = userRepository.findByEmailIgnoreCase(resolvedEmail);
        if (byEmail.isPresent()) {
            User existing = byEmail.get();
            UserOAuthAccount account = UserOAuthAccount.builder()
                    .user(existing)
                    .provider(provider)
                    .providerUserId(providerUserId)
                    .email(userInfo.getEmail())
                    .displayName(userInfo.getDisplayName())
                    .avatarUrl(userInfo.getAvatarUrl())
                    .build();
            userOAuthAccountRepository.save(account);
            log.info("Linked {} account '{}' to existing user (email match): {}",
                    provider, providerUserId, resolvedEmail);
            return existing;
        }

        log.info("Creating new user via {} OAuth2: {} ({})", provider, providerUserId, resolvedEmail);
        String username = resolveUsername(userInfo);
        String randomPassword = generateRandomPassword();
        Role defaultRole = roleRepository.findByNameIgnoreCase("STUDENT")
                .orElseThrow(() -> new RuntimeException("Default role STUDENT not found"));

        User newUser = User.builder()
                .username(username)
                .email(resolvedEmail)
                .password(passwordEncoder.encode(randomPassword))
                .enabled(true)
                .roles(new HashSet<>(Set.of(defaultRole)))
                .build();
        newUser = userRepository.save(newUser);

        UserOAuthAccount account = UserOAuthAccount.builder()
                .user(newUser)
                .provider(provider)
                .providerUserId(providerUserId)
                .email(userInfo.getEmail())
                .displayName(userInfo.getDisplayName())
                .avatarUrl(userInfo.getAvatarUrl())
                .build();
        userOAuthAccountRepository.save(account);

        log.info("Created new user {} with {} account '{}'", newUser.getEmail(), provider, providerUserId);
        return newUser;
    }

    private String resolveEmail(OAuthProvider provider, OAuthUserInfo userInfo) {
        if (userInfo.getEmail() != null && !userInfo.getEmail().isBlank()) {
            return userInfo.getEmail();
        }
        return userInfo.getProviderUserId() + "@" + provider.getRegistrationId() + ".oauth";
    }

    private String resolveUsername(OAuthUserInfo userInfo) {
        String base = userInfo.getUsername() != null ? userInfo.getUsername() : userInfo.getProviderUserId();
        if (!userRepository.existsByUsernameIgnoreCase(base)) {
            return base;
        }
        return base + "_" + UUID.randomUUID().toString().substring(0, 6);
    }

    private String generateRandomPassword() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
