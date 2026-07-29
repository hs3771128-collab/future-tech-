package com.futuretech.notification.api.dto;

import com.futuretech.notification.domain.NotificationStatus;
import com.futuretech.notification.domain.NotificationType;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationDTO(
    UUID id,
    UUID userId,
    String title,
    String message,
    NotificationType type,
    NotificationStatus status,
    String link,
    String relatedEntityType,
    UUID relatedEntityId,
    String relatedEntityName,
    LocalDateTime createdAt,
    LocalDateTime readAt
) {}
