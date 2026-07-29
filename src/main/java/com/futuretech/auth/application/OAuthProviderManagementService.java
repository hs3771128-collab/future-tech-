package com.futuretech.auth.application;

import com.futuretech.auth.api.dto.OAuthProviderStatus;
import com.futuretech.auth.domain.OAuthProvider;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.domain.UserOAuthAccount;
import com.futuretech.auth.domain.exception.UserNotFoundException;
import com.futuretech.auth.infrastructure.persistence.UserOAuthAccountRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class OAuthProviderManagementService {

    private static final Logger log = LoggerFactory.getLogger(OAuthProviderManagementService.class);

    private static final List<OAuthProvider> ACTIVE_PROVIDERS = List.of(
        OAuthProvider.GOOGLE,
        OAuthProvider.FACEBOOK,
        OAuthProvider.LINKEDIN,
        OAuthProvider.GITHUB
    );

    private final UserRepository userRepository;
    private final UserOAuthAccountRepository oAuthAccountRepository;

    @Transactional(readOnly = true)
    public List<OAuthProviderStatus> getProviderStatuses(String email) {
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            return List.of();
        }

        List<UserOAuthAccount> accounts = oAuthAccountRepository.findByUserId(user.getId());
        Map<OAuthProvider, UserOAuthAccount> accountMap = accounts.stream()
            .collect(Collectors.toMap(UserOAuthAccount::getProvider, a -> a, (a, b) -> a));

        List<OAuthProviderStatus> statuses = new ArrayList<>();
        for (OAuthProvider p : ACTIVE_PROVIDERS) {
            UserOAuthAccount account = accountMap.get(p);
            boolean linked = account != null;
            statuses.add(new OAuthProviderStatus(
                p.getRegistrationId(),
                linked,
                linked ? account.getDisplayName() : null,
                linked ? account.getAvatarUrl() : null
            ));
        }
        return statuses;
    }

    @Transactional(readOnly = true)
    public List<OAuthProviderStatus> getUnauthenticatedProviderStatuses() {
        List<OAuthProviderStatus> statuses = new ArrayList<>();
        for (OAuthProvider p : ACTIVE_PROVIDERS) {
            statuses.add(new OAuthProviderStatus(p.getRegistrationId(), false, null, null));
        }
        return statuses;
    }

    public String getLinkRedirect(String provider, String email) {
        OAuthProvider prov = parseProvider(provider);
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> UserNotFoundException.byEmail(email));

        boolean alreadyLinked = oAuthAccountRepository.findByUserId(user.getId()).stream()
            .anyMatch(a -> a.getProvider() == prov);
        if (alreadyLinked) {
            throw new IllegalArgumentException(provider + " is already linked");
        }

        return "/oauth2/authorization/" + provider;
    }

    public void unlinkProvider(String provider, String email) {
        OAuthProvider prov = parseProvider(provider);
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> UserNotFoundException.byEmail(email));

        List<UserOAuthAccount> accounts = oAuthAccountRepository.findByUserId(user.getId());
        UserOAuthAccount target = accounts.stream()
            .filter(a -> a.getProvider() == prov)
            .findFirst()
            .orElse(null);

        if (target == null) {
            throw new IllegalArgumentException(provider + " is not linked");
        }

        boolean hasPassword = user.getPassword() != null && !user.getPassword().isBlank();
        if (accounts.size() <= 1 && !hasPassword) {
            throw new IllegalArgumentException("Cannot unlink your only login method. Set a password first.");
        }

        oAuthAccountRepository.delete(target);
        log.info("Unlinked {} account from user: {}", provider, user.getEmail());
    }

    private OAuthProvider parseProvider(String provider) {
        try {
            OAuthProvider prov = OAuthProvider.fromRegistrationId(provider);
            if (!ACTIVE_PROVIDERS.contains(prov)) {
                throw new IllegalArgumentException("Provider not available: " + provider);
            }
            return prov;
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown provider: " + provider);
        }
    }
}
