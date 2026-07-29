package com.futuretech.auth.api.controller;

import com.futuretech.auth.api.dto.OAuthProviderStatus;
import com.futuretech.auth.domain.OAuthProvider;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.domain.UserOAuthAccount;
import com.futuretech.auth.infrastructure.persistence.UserOAuthAccountRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/oauth")
public class OAuthProviderController {

    private static final Logger log = LoggerFactory.getLogger(OAuthProviderController.class);
    private static final List<OAuthProvider> ACTIVE_PROVIDERS = List.of(
        OAuthProvider.GOOGLE,
        OAuthProvider.FACEBOOK,
        OAuthProvider.LINKEDIN,
        OAuthProvider.GITHUB
    );

    private final UserRepository userRepository;
    private final UserOAuthAccountRepository oAuthAccountRepository;

    public OAuthProviderController(UserRepository userRepository,
                                   UserOAuthAccountRepository oAuthAccountRepository) {
        this.userRepository = userRepository;
        this.oAuthAccountRepository = oAuthAccountRepository;
    }

    @GetMapping("/providers")
    public ResponseEntity<List<OAuthProviderStatus>> getProviders() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            List<OAuthProviderStatus> unauthenticated = new ArrayList<>();
            for (OAuthProvider p : ACTIVE_PROVIDERS) {
                unauthenticated.add(new OAuthProviderStatus(p.getRegistrationId(), false, null, null));
            }
            return ResponseEntity.ok(unauthenticated);
        }

        User user = userRepository.findByEmailIgnoreCase(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.ok(List.of());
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

        return ResponseEntity.ok(statuses);
    }

    @GetMapping("/status")
    public ResponseEntity<List<OAuthProviderStatus>> getStatus() {
        return getProviders();
    }

    @PostMapping("/link/{provider}")
    public ResponseEntity<Map<String, Object>> linkProvider(@PathVariable String provider, HttpSession session) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Not authenticated"));
        }

        OAuthProvider prov;
        try {
            prov = OAuthProvider.fromRegistrationId(provider);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Unknown provider: " + provider));
        }

        if (!ACTIVE_PROVIDERS.contains(prov)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Provider not available: " + provider));
        }

        User user = userRepository.findByEmailIgnoreCase(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "User not found"));
        }

        boolean alreadyLinked = oAuthAccountRepository.findByUserId(user.getId()).stream()
            .anyMatch(a -> a.getProvider() == prov);
        if (alreadyLinked) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", provider + " is already linked"));
        }

        session.setAttribute("OAUTH_LINK_USER_ID", user.getId());

        return ResponseEntity.ok(Map.of("success", true, "redirect", "/oauth2/authorization/" + provider));
    }

    @DeleteMapping("/unlink/{provider}")
    public ResponseEntity<Map<String, Object>> unlinkProvider(@PathVariable String provider) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "Not authenticated"));
        }

        OAuthProvider prov;
        try {
            prov = OAuthProvider.fromRegistrationId(provider);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Unknown provider: " + provider));
        }

        User user = userRepository.findByEmailIgnoreCase(auth.getName()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("success", false, "message", "User not found"));
        }

        List<UserOAuthAccount> accounts = oAuthAccountRepository.findByUserId(user.getId());

        UserOAuthAccount target = accounts.stream()
            .filter(a -> a.getProvider() == prov)
            .findFirst().orElse(null);

        if (target == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", provider + " is not linked"));
        }

        boolean hasPassword = user.getPassword() != null && !user.getPassword().isBlank();
        if (accounts.size() <= 1 && !hasPassword) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Cannot unlink your only login method. Set a password first."
            ));
        }

        oAuthAccountRepository.delete(target);
        log.info("Unlinked {} account from user: {}", provider, user.getEmail());

        return ResponseEntity.ok(Map.of("success", true, "message", provider + " unlinked successfully"));
    }
}
