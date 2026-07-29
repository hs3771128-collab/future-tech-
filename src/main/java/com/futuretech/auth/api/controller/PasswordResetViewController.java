package com.futuretech.auth.api.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PasswordResetViewController {

    @GetMapping("/auth/forgot-password")
    public String forgotPasswordPage() {
        return "auth/forgot-password";
    }

    @GetMapping("/auth/reset-password")
    public String resetPasswordPage(@RequestParam(required = false) String token) {
        return "auth/reset-password";
    }

    @GetMapping("/auth/verify-email")
    public String verifyEmailPage(@RequestParam(required = false) String token) {
        return "auth/verify-email";
    }
}
