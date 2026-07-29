package com.futuretech.shared.initializer;

import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.notification.domain.NotificationPreference;
import com.futuretech.notification.infrastructure.persistence.NotificationPreferenceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Order(4)
public class NotificationPreferenceInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(NotificationPreferenceInitializer.class);

    private final UserRepository userRepository;
    private final NotificationPreferenceRepository notificationPreferenceRepository;

    public NotificationPreferenceInitializer(UserRepository userRepository,
                                              NotificationPreferenceRepository notificationPreferenceRepository) {
        this.userRepository = userRepository;
        this.notificationPreferenceRepository = notificationPreferenceRepository;
    }

    @Override
    public void run(String... args) {
        log.info("Checking notification preferences initialization...");

        userRepository.findAll().forEach(user -> {
            if (notificationPreferenceRepository.findByUserId(user.getId()).isEmpty()) {
                NotificationPreference prefs = NotificationPreference.builder()
                        .userId(user.getId())
                        .emailEnabled(true)
                        .smsEnabled(false)
                        .inAppEnabled(true)
                        .updatedAt(LocalDateTime.now())
                        .build();
                notificationPreferenceRepository.save(prefs);
                log.info("Created notification preferences for user: {}", user.getUsername());
            }
        });

        log.info("Notification preferences initialization completed!");
    }
}
