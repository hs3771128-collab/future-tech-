package com.futuretech.uploads.infrastructure.persistence;

import com.futuretech.uploads.domain.UploadedFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UploadedFileRepository extends JpaRepository<UploadedFile, UUID> {
    List<UploadedFile> findByCategory(String category);
    List<UploadedFile> findByUploadedBy(UUID uploadedBy);
    List<UploadedFile> findByCategoryAndUploadedBy(String category, UUID uploadedBy);
}
