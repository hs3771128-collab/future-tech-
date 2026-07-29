package com.futuretech.notification.api.dto;

public record NotificationPreferenceDTO(
    boolean emailEnabled,
    boolean smsEnabled,
    boolean inAppEnabled
) {}
