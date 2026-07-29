package com.futuretech.auth.application;

public interface PasswordResetEmailService {
    void sendPasswordResetEmail(String to, String rawToken);
    void sendVerificationEmail(String to, String rawToken);
}
