package com.futuretech.support.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.shared.domain.exception.EntityNotFoundException;
import com.futuretech.support.api.dto.TicketAttachmentDTO;
import com.futuretech.support.domain.entity.Ticket;
import com.futuretech.support.domain.entity.TicketAttachment;
import com.futuretech.support.infrastructure.persistence.TicketAttachmentRepository;
import com.futuretech.support.infrastructure.persistence.TicketRepository;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/support")
public class TicketAttachmentRestController {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;
    private static final String[] ALLOWED_EXTENSIONS = {".pdf", ".jpg", ".jpeg", ".png", ".gif", ".doc", ".docx", ".xls", ".xlsx", ".zip", ".rar", ".7z", ".txt", ".log", ".csv"};

    private final TicketAttachmentRepository attachmentRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    public TicketAttachmentRestController(TicketAttachmentRepository attachmentRepository,
                                          TicketRepository ticketRepository,
                                          UserRepository userRepository) {
        this.attachmentRepository = attachmentRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    @PostMapping("/tickets/{ticketId}/attachments")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TicketAttachmentDTO>> uploadAttachment(
            @PathVariable UUID ticketId,
            @RequestParam("file") MultipartFile file,
            Principal principal) {
        User user = getUser(principal);
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));

        boolean isParticipant = ticket.getReportedBy().equals(user.getId())
                || (ticket.getAssignedTo() != null && ticket.getAssignedTo().equals(user.getId()));
        boolean isHelpdesk = user.getRoles().stream().anyMatch(r -> r.getName().equals("HELPDESK"));
        if (!isParticipant && !isHelpdesk) {
            return ResponseEntity.status(403).body(ApiResponse.error("You are not authorized to attach files to this ticket"));
        }

        validateFile(file);

        String originalFilename = file.getOriginalFilename();
        String ext = getExtension(originalFilename);
        String storedName = UUID.randomUUID().toString() + ext;
        String subfolder = "uploads/support";
        Path uploadDir = Paths.get(subfolder);

        try {
            Files.createDirectories(uploadDir);
            Path filePath = uploadDir.resolve(storedName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            TicketAttachment attachment = TicketAttachment.builder()
                    .ticketId(ticketId)
                    .fileName(originalFilename)
                    .storedName(storedName)
                    .filePath(filePath.toAbsolutePath().toString())
                    .fileSize(file.getSize())
                    .contentType(file.getContentType())
                    .uploadedBy(user.getId())
                    .build();
            attachment = attachmentRepository.save(attachment);

            return ResponseEntity.ok(ApiResponse.success("File uploaded", toDTO(attachment, user.getUsername())));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(ApiResponse.error("Upload failed: " + e.getMessage()));
        }
    }

    @GetMapping("/tickets/{ticketId}/attachments")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<TicketAttachmentDTO>>> listAttachments(
            @PathVariable UUID ticketId, Principal principal) {
        User user = getUser(principal);
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));

        boolean isParticipant = ticket.getReportedBy().equals(user.getId())
                || (ticket.getAssignedTo() != null && ticket.getAssignedTo().equals(user.getId()));
        boolean isHelpdesk = user.getRoles().stream().anyMatch(r -> r.getName().equals("HELPDESK"));
        if (!isParticipant && !isHelpdesk) {
            return ResponseEntity.status(403).body(ApiResponse.error("Access denied"));
        }

        List<TicketAttachmentDTO> dtos = attachmentRepository
                .findByTicketIdAndIsRemovedFalseOrderByCreatedAtAsc(ticketId)
                .stream().map(a -> {
                    User uploader = a.getUploadedBy() != null
                            ? userRepository.findById(a.getUploadedBy()).orElse(null) : null;
                    return toDTO(a, uploader != null ? uploader.getUsername() : "Unknown");
                }).collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success("OK", dtos));
    }

    @GetMapping("/attachments/{id}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable UUID id, Principal principal) {
        User user = getUser(principal);
        TicketAttachment attachment = attachmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Attachment", id));

        Ticket ticket = ticketRepository.findById(attachment.getTicketId())
                .orElseThrow(() -> new EntityNotFoundException("Ticket", attachment.getTicketId()));

        boolean isParticipant = ticket.getReportedBy().equals(user.getId())
                || (ticket.getAssignedTo() != null && ticket.getAssignedTo().equals(user.getId()));
        boolean isHelpdesk = user.getRoles().stream().anyMatch(r -> r.getName().equals("HELPDESK"));
        if (!isParticipant && !isHelpdesk) {
            return ResponseEntity.status(403).build();
        }

        try {
            Path filePath = Paths.get(attachment.getFilePath());
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists()) {
                return ResponseEntity.notFound().build();
            }
            String contentType = Files.probeContentType(filePath);
            if (contentType == null) contentType = "application/octet-stream";

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .headers(headers -> headers.setContentDisposition(
                            ContentDisposition.builder("inline")
                                    .filename(attachment.getFileName())
                                    .build()))
                    .body(resource);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @DeleteMapping("/attachments/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> removeAttachment(@PathVariable UUID id, Principal principal) {
        User user = getUser(principal);
        TicketAttachment attachment = attachmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Attachment", id));

        Ticket ticket = ticketRepository.findById(attachment.getTicketId())
                .orElseThrow(() -> new EntityNotFoundException("Ticket", attachment.getTicketId()));

        boolean isOwner = attachment.getUploadedBy() != null && attachment.getUploadedBy().equals(user.getId());
        boolean isHelpdesk = user.getRoles().stream().anyMatch(r -> r.getName().equals("HELPDESK"));
        if (!isOwner && !isHelpdesk) {
            return ResponseEntity.status(403).body(ApiResponse.error("Access denied"));
        }

        attachment.setRemoved(true);
        attachmentRepository.save(attachment);
        return ResponseEntity.ok(ApiResponse.success("Attachment removed", null));
    }

    private TicketAttachmentDTO toDTO(TicketAttachment a, String uploaderName) {
        return new TicketAttachmentDTO(
                a.getId(), a.getTicketId(), a.getFileName(),
                a.getFileSize(), a.getContentType(), uploaderName,
                a.getCreatedAt(), "/api/support/attachments/" + a.getId() + "/download"
        );
    }

    private User getUser(Principal principal) {
        return userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new EntityNotFoundException("User", principal.getName()));
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new IllegalArgumentException("Please select a file");
        if (file.getSize() > MAX_FILE_SIZE)
            throw new IllegalArgumentException("File exceeds 10MB limit");
        String filename = file.getOriginalFilename();
        if (filename == null || !isValidType(filename))
            throw new IllegalArgumentException("File type not allowed");
    }

    private boolean isValidType(String filename) {
        String lower = filename.toLowerCase();
        for (String ext : ALLOWED_EXTENSIONS) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    private String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(dot) : "";
    }
}
