package com.futuretech.shared.infrastructure.email;

import com.futuretech.auth.domain.User;
import com.futuretech.notification.domain.NotificationPreference;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.notification.infrastructure.persistence.NotificationPreferenceRepository;
import com.futuretech.notification.application.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Primary
@Profile("dev")
public class DevEmailService extends EmailService {

    private static final Logger log = LoggerFactory.getLogger(DevEmailService.class);

    private final DevEmailCapture capture;

    public DevEmailService(DevEmailCapture capture,
                           NotificationPreferenceRepository preferenceRepository) {
        super( preferenceRepository, null );
        this.capture = capture;
    }

    @Override
    public void sendNotification(User user, String title, String message,
                                  NotificationType type, String link) {
        Optional<NotificationPreference> prefsOpt = getPreferenceRepository().findByUserId(user.getId());
        if (prefsOpt.isEmpty() || !prefsOpt.get().isEmailEnabled()) {
            return;
        }
        capture.capture(user.getEmail(), "[Future Tech] " + title,
                "Notification: " + message + (link != null ? "\nLink: " + link : ""));
    }

    @Override
    public void sendTransactionalEmail(String to, String subject, String body) {
        capture.capture(to, subject, body);
    }
}
