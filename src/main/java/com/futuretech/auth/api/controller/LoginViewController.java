package com.futuretech.shared.api.controller;

import com.futuretech.auth.domain.OAuthProvider;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserOAuthAccountRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collections;
import java.util.List;

@Controller
public class LoginViewController {

    private final UserRepository userRepository;
    private final UserOAuthAccountRepository oAuthAccountRepository;

    @Autowired(required = false)
    private ClientRegistrationRepository clientRegistrationRepository;

public LoginViewController(UserRepository userRepository,
                                UserOAuthAccountRepository oAuthAccountRepository) {
        this.userRepository = userRepository;
        this.oAuthAccountRepository = oAuthAccountRepository;
    }

    private String resolveLandingPage(Authentication auth) {
        if (auth == null) {
        return "redirect:/index";
        }

        for (GrantedAuthority authority : auth.getAuthorities()) {
            String role = authority.getAuthority();
            if ("ROLE_ADMIN".equals(role)) {
                return "redirect:/admin/dashboard";
            }
            if ("ROLE_STUDENT".equals(role)) {
                return "redirect:/student/dashboard";
            }
            if ("ROLE_LECTURER".equals(role)) {
                return "redirect:/lecturer/dashboard";
            }
            if ("ROLE_FINANCE".equals(role)) {
                return "redirect:/finance/dashboard";
            }
            if ("ROLE_CANTEEN_STAFF".equals(role)) {
                return "redirect:/canteen/dashboard";
            }
            if ("ROLE_LEAD_GENERATOR".equals(role)) {
                return "redirect:/generator/dashboard";
            }
            if ("ROLE_ADMISSION_COUNSELOR".equals(role)) {
                return "redirect:/counselor/dashboard";
            }
            if ("ROLE_HELPDESK".equals(role)) {
                return "redirect:/helpdesk/dashboard";
            }
        }

        return "redirect:/index";
    }

    @GetMapping("/login")
    public String loginPage(Model model,
                            @RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            HttpSession session) {
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid username or password.");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "Logged out successfully.");
        }

        String lockoutMessage = (String) session.getAttribute("lockoutMessage");
        if (lockoutMessage != null) {
            model.addAttribute("lockoutMessage", lockoutMessage);
            session.removeAttribute("lockoutMessage");
            model.addAttribute("isAccountLocked", true);
        }

        String lockedUntil = (String) session.getAttribute("lockedUntil");
        if (lockedUntil != null) {
            model.addAttribute("lockedUntil", lockedUntil);
        }

        String lastEmail = (String) session.getAttribute("lastLoginEmail");
        if (lastEmail != null) {
            model.addAttribute("lastEmail", lastEmail);
            session.removeAttribute("lastLoginEmail");
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            model.addAttribute("alreadyLoggedIn", true);
        }

        List<String> configuredProviders = clientRegistrationRepository != null
                ? List.of("google", "github", "facebook", "linkedin").stream()
                    .filter(id -> clientRegistrationRepository.findByRegistrationId(id) != null)
                    .toList()
                : Collections.emptyList();
        model.addAttribute("oauthProviders", configuredProviders);

        return "auth/login";
    }

    @GetMapping("/")
    public String homePage() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // Logic: Agar logged in ho toh dashboard, warna login page
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            return resolveLandingPage(auth);
        }
        return "redirect:/index";
    }

    @GetMapping("/link/{provider}")
    public String linkProvider(@PathVariable String provider, HttpSession session) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            return "redirect:/login";
        }

        try {
            OAuthProvider.fromRegistrationId(provider);
        } catch (IllegalArgumentException e) {
            return "redirect:/student/profile?error=invalid_provider";
        }

        String email = auth.getName();
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            session.setAttribute("OAUTH_LINK_USER_ID", user.getId());
        });

        return "redirect:/oauth2/authorization/" + provider;
    }

    @GetMapping("/unlink/{provider}")
    public String unlinkProvider(@PathVariable String provider) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            return "redirect:/login";
        }

        OAuthProvider prov;
        try {
            prov = OAuthProvider.fromRegistrationId(provider);
        } catch (IllegalArgumentException e) {
            return "redirect:/student/profile?error=invalid_provider";
        }

        User user = userRepository.findByEmailIgnoreCase(auth.getName()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        var accounts = oAuthAccountRepository.findByUserId(user.getId());
        boolean isLinked = accounts.stream().anyMatch(a -> a.getProvider() == prov);
        if (!isLinked) {
            return "redirect:/student/profile?error=not_linked";
        }

        long linkedCount = accounts.size();
        boolean hasPassword = user.getPassword() != null && !user.getPassword().isBlank();
        if (linkedCount <= 1 && !hasPassword) {
            return "redirect:/student/profile?error=cannot_unlink_last";
        }

        accounts.stream()
            .filter(a -> a.getProvider() == prov)
            .findFirst()
            .ifPresent(oAuthAccountRepository::delete);

        return "redirect:/student/profile?success=unlinked";
    }
}
