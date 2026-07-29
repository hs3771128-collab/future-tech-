package com.futuretech.uploads.api.controller;

import com.futuretech.shared.api.ApiResponse;
import com.futuretech.uploads.api.dto.UploadResponse;
import com.futuretech.uploads.application.UploadService;
import com.futuretech.uploads.domain.UploadedFile;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/uploads")
public class UploadRestController {

    private final UploadService uploadService;

    public UploadRestController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping("/receipt")
    @PreAuthorize("hasAuthority('finance:write') or hasAuthority('profile:write')")
    public ResponseEntity<ApiResponse<UploadResponse>> uploadReceipt(@RequestParam("file") MultipartFile file) {
        return uploadFile(file, "receipts", "/api/uploads/files/");
    }

    @PostMapping("/handout")
    @PreAuthorize("hasAuthority('lecturer:write') or hasAuthority('academics:write')")
    public ResponseEntity<ApiResponse<UploadResponse>> uploadHandout(@RequestParam("file") MultipartFile file) {
        return uploadFile(file, "handouts", "/uploads/handouts/");
    }

    @PostMapping("/assignment")
    @PreAuthorize("hasAuthority('profile:write')")
    public ResponseEntity<ApiResponse<UploadResponse>> uploadAssignment(@RequestParam("file") MultipartFile file) {
        return uploadFile(file, "assignments", "/uploads/assignments/");
    }

    @PostMapping("/canteen")
    @PreAuthorize("hasAuthority('canteen:write')")
    public ResponseEntity<ApiResponse<UploadResponse>> uploadCanteenImage(@RequestParam("file") MultipartFile file) {
        return uploadFile(file, "canteen", "/api/uploads/canteen/");
    }

    @GetMapping("/canteen/{filename:.+}")
    public ResponseEntity<Resource> serveCanteenFile(@PathVariable String filename) {
        return serveFile("uploads/canteen", filename);
    }

    @GetMapping("/files/{filename:.+}")
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        return serveFile("uploads/receipts", filename);
    }

    private ResponseEntity<ApiResponse<UploadResponse>> uploadFile(MultipartFile file, String category, String urlPrefix) {
        try {
            UploadedFile uploaded = uploadService.saveFile(file, category, urlPrefix);
            return ResponseEntity.ok(ApiResponse.success("File uploaded successfully", UploadService.toDTO(uploaded)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(ApiResponse.error(e.getMessage()));
        }
    }

    private ResponseEntity<Resource> serveFile(String baseDir, String filename) {
        Resource resource = uploadService.serveFile(baseDir, filename);
        if (resource == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            String contentType = uploadService.detectContentType(Path.of(filename));
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .headers(headers -> headers.setContentDisposition(
                            ContentDisposition.builder("inline").filename(resource.getFilename()).build()))
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
