package com.futuretech.uploads.api.dto;

import java.time.LocalDateTime;

public record UploadResponse(
    String id,
    String storedFilename,
    String originalFilename,
    String contentType,
    long fileSize,
    String uploadedBy,
    LocalDateTime createdAt
) {}
