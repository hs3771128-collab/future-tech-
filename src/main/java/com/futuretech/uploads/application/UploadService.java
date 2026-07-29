package com.futuretech.uploads.application;

import com.futuretech.uploads.api.dto.UploadResponse;
import com.futuretech.uploads.domain.UploadedFile;
import com.futuretech.uploads.infrastructure.persistence.UploadedFileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class UploadService {

    private static final Logger log = LoggerFactory.getLogger(UploadService.class);

    private final UploadedFileRepository uploadedFileRepository;

    @Value("${upload.path:uploads/receipts}")
    private String uploadPath;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final String[] ALLOWED_EXTENSIONS = {".pdf", ".jpg", ".jpeg", ".png"};

    public UploadService(UploadedFileRepository uploadedFileRepository) {
        this.uploadedFileRepository = uploadedFileRepository;
    }

    public UploadedFile saveFile(MultipartFile file, String category, String urlPrefix) {
        validateFile(file);

        String originalFilename = file.getOriginalFilename();
        String fileExtension = getFileExtension(originalFilename);
        String uniqueFilename = UUID.randomUUID().toString() + fileExtension;
        String subfolder = getSubfolderForCategory(category);

        Path uploadDir = Paths.get(subfolder);
        try {
            Files.createDirectories(uploadDir);
            Path filePath = uploadDir.resolve(uniqueFilename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            String fileUrl = urlPrefix + uniqueFilename;

            UploadedFile uploadedFile = new UploadedFile();
            uploadedFile.setOriginalFilename(originalFilename);
            uploadedFile.setStoredFilename(uniqueFilename);
            uploadedFile.setFilePath(filePath.toAbsolutePath().toString());
            uploadedFile.setFileUrl(fileUrl);
            uploadedFile.setFileSize(file.getSize());
            uploadedFile.setContentType(file.getContentType());
            uploadedFile.setCategory(category);

            return uploadedFileRepository.save(uploadedFile);
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload file: " + e.getMessage(), e);
        }
    }

    public List<UploadedFile> getFilesByCategory(String category) {
        return uploadedFileRepository.findByCategory(category);
    }

    public List<UploadedFile> getFilesByUploader(UUID uploadedBy) {
        return uploadedFileRepository.findByUploadedBy(uploadedBy);
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file to upload");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size exceeds maximum limit of 5MB");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !isValidFileType(originalFilename)) {
            throw new IllegalArgumentException("Invalid file type. Only PDF, JPG, JPEG, and PNG files are allowed");
        }
    }

    private boolean isValidFileType(String filename) {
        String lower = filename.toLowerCase();
        for (String ext : ALLOWED_EXTENSIONS) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    private String getFileExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(dot) : "";
    }

    public String detectContentType(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        if (fileName.endsWith(".pdf")) return "application/pdf";
        if (fileName.endsWith(".png")) return "image/png";
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }

    public Resource serveFile(String baseDir, String filename) {
        try {
            Path filePath = Paths.get(baseDir).resolve(filename).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
        } catch (MalformedURLException e) {
            log.warn("Failed to serve file {}: {}", filename, e.getMessage());
        }
        return null;
    }

    public static UploadResponse toDTO(UploadedFile file) {
        return new UploadResponse(
            file.getId().toString(),
            file.getStoredFilename(),
            file.getOriginalFilename(),
            file.getContentType(),
            file.getFileSize(),
            file.getUploadedBy() != null ? file.getUploadedBy().toString() : null,
            file.getCreatedAt()
        );
    }

    private String getSubfolderForCategory(String category) {
        return switch (category) {
            case "receipts" -> "uploads/receipts";
            case "handouts" -> "uploads/handouts";
            case "assignments" -> "uploads/assignments";
            case "canteen" -> "uploads/canteen";
            default -> uploadPath;
        };
    }
}
