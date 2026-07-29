package com.futuretech.notification.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.finance.application.FinanceService;
import com.futuretech.finance.domain.FeeInvoice;
import com.futuretech.notification.api.dto.NotificationDTO;
import com.futuretech.notification.api.dto.NotificationPreferenceDTO;
import com.futuretech.notification.application.NotificationService;
import com.futuretech.notification.domain.Notification;
import com.futuretech.notification.domain.NotificationPreference;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.student.application.StudentService;
import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Enrollment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications")
public class NotificationRestController {

    private static final Logger log = LoggerFactory.getLogger(NotificationRestController.class);

    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final StudentService studentService;
    private final AcademicsService academicsService;
    private final FinanceService financeService;

    public NotificationRestController(NotificationService notificationService,
                                  UserRepository userRepository,
                                  StudentService studentService,
                                  AcademicsService academicsService,
                                  FinanceService financeService) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.studentService = studentService;
        this.academicsService = academicsService;
        this.financeService = financeService;
    }

    private UUID resolveUserId() {
        String email = com.futuretech.shared.utils.SecurityUtils.getCurrentUsername();
        if (email == null) {
            throw new AccessDeniedException("Not authenticated");
        }
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccessDeniedException("User not found"));
        return user.getId();
    }

    @GetMapping
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<List<NotificationDTO>>> getNotifications() {
        UUID userId = resolveUserId();
        List<Notification> notifications = notificationService.getUserNotifications(userId);
        List<NotificationDTO> dtos = notifications.stream().map(this::toDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Notifications retrieved", dtos));
    }

    @GetMapping("/unread")
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<List<NotificationDTO>>> getUnreadNotifications() {
        UUID userId = resolveUserId();
        List<Notification> notifications = notificationService.getUnreadNotifications(userId);
        List<NotificationDTO> dtos = notifications.stream().map(this::toDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Unread notifications retrieved", dtos));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount() {
        UUID userId = resolveUserId();
        long count = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(ApiResponse.success("Unread count retrieved", Map.of("count", count)));
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("hasAuthority('notification:write')")
    public ResponseEntity<ApiResponse<NotificationDTO>> markAsRead(@PathVariable UUID id) {
        UUID userId = resolveUserId();
        Notification notification = notificationService.markAsRead(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Notification marked as read", toDTO(notification)));
    }

    @PostMapping("/read-all")
    @PreAuthorize("hasAuthority('notification:write')")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead() {
        UUID userId = resolveUserId();
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponse.success("All notifications marked as read", null));
    }

    @GetMapping("/preferences")
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<NotificationPreferenceDTO>> getPreferences() {
        UUID userId = resolveUserId();
        NotificationPreference prefs = notificationService.getPreferences(userId);
        return ResponseEntity.ok(ApiResponse.success("Preferences retrieved", toPrefDTO(prefs)));
    }

    @PutMapping("/preferences")
    @PreAuthorize("hasAuthority('notification:write')")
    public ResponseEntity<ApiResponse<NotificationPreferenceDTO>> updatePreferences(
            @RequestBody NotificationPreferenceDTO dto) {
        UUID userId = resolveUserId();
        NotificationPreference prefs = notificationService.updatePreferences(
                userId, dto.emailEnabled(), dto.smsEnabled(), dto.inAppEnabled());
        return ResponseEntity.ok(ApiResponse.success("Preferences updated", toPrefDTO(prefs)));
    }

    private NotificationDTO toDTO(Notification n) {
        String relatedEntityName = null;
        if (n.getRelatedEntityId() != null) {
            try {
                String type = n.getRelatedEntityType();
                if ("ENROLLMENT".equals(type)) {
                    Enrollment enrollment = academicsService.getEnrollmentById(n.getRelatedEntityId());
                    var student = studentService.getStudentById(enrollment.getStudentId());
                    relatedEntityName = student.getName();
                } else if ("INVOICE".equals(type)) {
                    FeeInvoice invoice = financeService.getInvoiceById(n.getRelatedEntityId());
                    var student = studentService.getStudentById(invoice.getStudentId());
                    relatedEntityName = student.getName();
                }
            } catch (Exception e) {
                log.debug("Failed to resolve related entity name for notification {}: {}", n.getId(), e.getMessage());
            }
        }
        return new NotificationDTO(
            n.getId(), n.getUserId(), n.getTitle(), n.getMessage(),
            n.getType(), n.getStatus(), n.getLink(),
            n.getRelatedEntityType(), n.getRelatedEntityId(), relatedEntityName,
            n.getCreatedAt(), n.getReadAt()
        );
    }

    private NotificationPreferenceDTO toPrefDTO(NotificationPreference p) {
        return new NotificationPreferenceDTO(p.isEmailEnabled(), p.isSmsEnabled(), p.isInAppEnabled());
    }
}
