package com.futuretech.shared.api.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginViewController {

    private String resolveLandingPage(Authentication auth) {
        if (auth == null) {
            return "redirect:/login";
        }

        for (GrantedAuthority authority : auth.getAuthorities()) {
            String role = authority.getAuthority();
            if ("ROLE_ADMIN".equals(role)) {
                return "redirect:/admin/dashboard";
            }
            if ("ROLE_STUDENT".equals(role)) {
                return "redirect:/student/dashboard";
            }
            if ("ROLE_CANTEEN_STAFF".equals(role)) {
                return "redirect:/canteen/menu";
            }
        }

        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage(Model model,
                            @RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout) {

        // Fix: Check if user is already logged in
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            return resolveLandingPage(auth);
        }

        if (error != null) {
            model.addAttribute("errorMessage", "Invalid username or password.");
        }

        if (logout != null) {
            model.addAttribute("successMessage", "Logged out successfully.");
        }

        return "auth/login"; // src/main/resources/templates/auth/login.html
    }

    @GetMapping("/")
    public String homePage() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // Logic: Agar logged in ho toh dashboard, warna login page
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            return resolveLandingPage(auth);
        }
        return "redirect:/login";
    }
}
