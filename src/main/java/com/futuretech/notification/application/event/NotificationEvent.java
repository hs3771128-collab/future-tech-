package com.futuretech.notification.application.event;

import com.futuretech.notification.domain.NotificationType;

import java.util.UUID;

public class NotificationEvent {

    private final UUID userId;
    private final String title;
    private final String message;
    private final NotificationType type;
    private final String link;
    private final String relatedEntityType;
    private final UUID relatedEntityId;

    public NotificationEvent(UUID userId, String title, String message, NotificationType type,
                             String link, String relatedEntityType, UUID relatedEntityId) {
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.link = link;
        this.relatedEntityType = relatedEntityType;
        this.relatedEntityId = relatedEntityId;
    }

    public UUID getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public NotificationType getType() { return type; }
    public String getLink() { return link; }
    public String getRelatedEntityType() { return relatedEntityType; }
    public UUID getRelatedEntityId() { return relatedEntityId; }
}
