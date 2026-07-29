package com.futuretech.student.api.dto;

public record NotificationUpdateRequest(
    Boolean emailNotifications,
    Boolean smsNotifications,
    Boolean inAppNotifications
) {}
