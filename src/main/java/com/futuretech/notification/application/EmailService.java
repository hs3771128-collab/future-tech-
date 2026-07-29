package com.futuretech.notification.application;

import com.futuretech.auth.domain.User;
import com.futuretech.notification.domain.NotificationPreference;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.notification.infrastructure.persistence.NotificationPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.util.Optional;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String FROM = "noreply@futuretech.edu";

    private final JavaMailSender mailSender;
    private final NotificationPreferenceRepository preferenceRepository;

    public EmailService(NotificationPreferenceRepository preferenceRepository,
                        JavaMailSender mailSender) {
        this.mailSender = mailSender;
        this.preferenceRepository = preferenceRepository;
    }

    public NotificationPreferenceRepository getPreferenceRepository() {
        return preferenceRepository;
    }

    public void sendNotification(User user, String title, String message,
                                  NotificationType type, String link) {
        Optional<NotificationPreference> prefsOpt = preferenceRepository.findByUserId(user.getId());
        if (prefsOpt.isEmpty() || !prefsOpt.get().isEmailEnabled()) {
            return;
        }
        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");
            helper.setFrom(FROM);
            helper.setTo(user.getEmail());
            helper.setSubject("[Future Tech] " + title);
            helper.setText(buildHtmlBody(title, message, type, link), true);
            mailSender.send(mime);
            log.info("Email sent to {} for notification: {}", user.getEmail(), title);
        } catch (Exception e) {
            log.warn("Failed to send email to {}: {}", user.getEmail(), e.getMessage());
        }
    }

    private String buildHtmlBody(String title, String message, NotificationType type, String link) {
        String icon = switch (type) {
            case ENROLLMENT -> "\uD83C\uDF93";
            case PAYMENT -> "\uD83D\uDCB0";
            case ACADEMIC -> "\uD83D\uDCDA";
            case CANTEEN -> "\uD83C\uDF7D\uFE0F";
            case LMS -> "\uD83D\uDCD1";
            case SYSTEM, GENERAL -> "\uD83D\uDD14";
            case LEAD -> "\uD83D\uDCE6";
            case HELPDESK -> "\uD83D\uDEE0\uFE0F";
        };
        return """
            <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 2rem;">
                <div style="background: linear-gradient(135deg, #1e1b4b 0%%, #312e81 100%%); color: white; padding: 1.5rem; border-radius: 12px 12px 0 0; text-align: center;">
                    <span style="font-size: 2rem;">%s</span>
                    <h2 style="margin: 0.5rem 0 0; font-weight: 600;">%s</h2>
                </div>
                <div style="background: #ffffff; border: 1px solid #e2e8f0; border-top: none; padding: 1.5rem; border-radius: 0 0 12px 12px;">
                    <p style="color: #475569; font-size: 1rem; line-height: 1.6;">%s</p>
                    %s
                    <hr style="border: none; border-top: 1px solid #f1f5f9; margin: 1.5rem 0;">
                    <p style="color: #94a3b8; font-size: 0.8rem; text-align: center;">
                        This is an automated notification from Future Tech University Portal.<br>
                        You can manage your notification preferences in your account settings.
                    </p>
                </div>
            </div>
            """.formatted(
                icon,
                escapeHtml(title),
                escapeHtml(message),
                link != null && !link.isBlank()
                    ? "<p style=\"text-align: center; margin-top: 1rem;\"><a href=\"" + escapeHtml(link) + "\" style=\"display: inline-block; background: #6366f1; color: white; text-decoration: none; padding: 0.7rem 1.5rem; border-radius: 8px; font-weight: 500;\">View Details</a></p>"
                    : ""
            );
    }

    public void sendTransactionalEmail(String to, String subject, String body) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send email to {}", to, e);
        }
    }

    private String escapeHtml(String value) {
        if (value == null) return "";
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
