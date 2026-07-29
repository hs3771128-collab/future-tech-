package com.futuretech.notification.application.event;

import com.futuretech.notification.application.NotificationService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventListener {

    private final NotificationService notificationService;

    public NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @EventListener
    public void handleNotification(NotificationEvent event) {
        notificationService.createNotification(
            event.getUserId(),
            event.getTitle(),
            event.getMessage(),
            event.getType(),
            event.getLink(),
            event.getRelatedEntityType(),
            event.getRelatedEntityId()
        );
    }
}
