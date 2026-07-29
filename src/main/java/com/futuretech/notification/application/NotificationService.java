package com.futuretech.notification.application;

import com.futuretech.notification.domain.Notification;
import com.futuretech.notification.domain.NotificationPreference;
import com.futuretech.notification.domain.NotificationStatus;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.notification.infrastructure.persistence.NotificationPreferenceRepository;
import com.futuretech.notification.infrastructure.persistence.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationPreferenceRepository preferenceRepository) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
    }

    public Notification createNotification(UUID userId, String title, String message,
                                           NotificationType type, String link,
                                           String relatedEntityType, UUID relatedEntityId) {
        Notification notification = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .type(type)
                .status(NotificationStatus.UNREAD)
                .link(link)
                .relatedEntityType(relatedEntityType)
                .relatedEntityId(relatedEntityId)
                .createdAt(LocalDateTime.now())
                .build();
        return notificationRepository.save(notification);
    }

    public List<Notification> getUserNotifications(UUID userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Notification> getUnreadNotifications(UUID userId) {
        return notificationRepository.findByUserIdAndStatusOrderByCreatedAtDesc(
                userId, NotificationStatus.UNREAD);
    }

    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndStatus(userId, NotificationStatus.UNREAD);
    }

    public Notification markAsRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
        if (!notification.getUserId().equals(userId)) {
            throw new SecurityException("Access denied: notification does not belong to user");
        }
        notification.markAsRead();
        return notificationRepository.save(notification);
    }

    public void markAllAsRead(UUID userId) {
        List<Notification> unread = getUnreadNotifications(userId);
        for (Notification n : unread) {
            n.markAsRead();
        }
        notificationRepository.saveAll(unread);
    }

    public NotificationPreference getPreferences(UUID userId) {
        return preferenceRepository.findByUserId(userId)
                .orElseGet(() -> {
                    NotificationPreference defaults = NotificationPreference.builder()
                            .userId(userId)
                            .emailEnabled(true)
                            .smsEnabled(false)
                            .inAppEnabled(true)
                            .updatedAt(LocalDateTime.now())
                            .build();
                    return preferenceRepository.save(defaults);
                });
    }

    public NotificationPreference updatePreferences(UUID userId, boolean emailEnabled,
                                                     boolean smsEnabled, boolean inAppEnabled) {
        NotificationPreference prefs = getPreferences(userId);
        prefs.setEmailEnabled(emailEnabled);
        prefs.setSmsEnabled(smsEnabled);
        prefs.setInAppEnabled(inAppEnabled);
        prefs.setUpdatedAt(LocalDateTime.now());
        return preferenceRepository.save(prefs);
    }
}
