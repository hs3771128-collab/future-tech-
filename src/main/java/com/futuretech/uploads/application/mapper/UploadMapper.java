package com.futuretech.uploads.application.mapper;

import com.futuretech.uploads.api.dto.UploadResponse;
import com.futuretech.uploads.domain.UploadedFile;

public final class UploadMapper {

    private UploadMapper() {}

    public static UploadResponse toResponse(UploadedFile file) {
        return new UploadResponse(
                file.getId() != null ? file.getId().toString() : null,
                file.getStoredFilename(),
                file.getOriginalFilename(),
                file.getContentType(),
                file.getFileSize(),
                file.getUploadedBy() != null ? file.getUploadedBy().toString() : null,
                file.getCreatedAt()
        );
    }
}
