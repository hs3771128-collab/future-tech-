package com.futuretech.student.api.controller;

import com.futuretech.auth.application.AuthService;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.notification.application.NotificationService;
import com.futuretech.shared.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;

@RestController
@RequestMapping("/api/student/settings")
@PreAuthorize("hasAuthority('profile:write')")
public class StudentSettingsRestController {

    private final UserRepository userRepository;
    private final AuthService authService;
    private final com.futuretech.student.application.StudentService studentService;
    private final NotificationService notificationService;

    public StudentSettingsRestController(UserRepository userRepository, AuthService authService, 
                                    com.futuretech.student.application.StudentService studentService,
                                    NotificationService notificationService) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.studentService = studentService;
        this.notificationService = notificationService;
    }

    private Optional<User> resolveCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName());
    }

    @PostMapping("/password")
    public ResponseEntity<ApiResponse<Void>> updatePassword(Authentication authentication,
                                                            @RequestBody Map<String, String> payload) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(ApiResponse.error("Unauthorized"));
        }

        String currentPassword = payload.get("currentPassword");
        String newPassword = payload.get("newPassword");

        if (currentPassword == null || currentPassword.isBlank() || newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Current password and new password are required"));
        }

        authService.changePassword(userOpt.get().getId(), currentPassword, newPassword);
        return ResponseEntity.ok(ApiResponse.success("Password updated successfully", null));
    }

    @PostMapping("/update")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updatePersonalInfo(Authentication authentication,
                                                                                @RequestBody Map<String, Object> payload) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(ApiResponse.error("Unauthorized"));
        }

        User user = userOpt.get();
        
        // Find student by userId
        Optional<com.futuretech.student.domain.Student> studentOpt = studentService.getStudentByUserId(user.getId());
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(404).body(ApiResponse.error("Student profile not found"));
        }
        
        com.futuretech.student.domain.Student student = studentOpt.get();
        
        // Check email change first (may reject early)
        if (payload.containsKey("email") && payload.get("email") != null) {
            String newEmail = ((String) payload.get("email")).trim();
            if (!newEmail.equalsIgnoreCase(user.getEmail())) {
                if (userRepository.findByEmailIgnoreCase(newEmail).isPresent()) {
                    return ResponseEntity.badRequest().body(ApiResponse.error("Email already in use by another account"));
                }
                user.setEmail(newEmail);
                userRepository.save(user);
                student.setEmail(newEmail);
            }
        }

        // Update student fields from payload
        if (payload.containsKey("phone")) {
            student.setPhone((String) payload.get("phone"));
        }
        if (payload.containsKey("address")) {
            student.setAddress((String) payload.get("address"));
        }
        if (payload.containsKey("name")) {
            student.setName((String) payload.get("name"));
        }

        studentService.updateStudent(student.getId(), student);

        return ResponseEntity.ok(ApiResponse.success("Personal information updated successfully", payload));
    }

    @PostMapping("/notifications")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateNotifications(Authentication authentication,
                                                                                  @RequestBody Map<String, Object> payload) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(ApiResponse.error("Unauthorized"));
        }

        boolean emailEnabled = payload.containsKey("emailNotifications")
                ? Boolean.TRUE.equals(payload.get("emailNotifications")) : true;
        boolean smsEnabled = payload.containsKey("smsNotifications")
                ? Boolean.TRUE.equals(payload.get("smsNotifications")) : false;
        boolean inAppEnabled = payload.containsKey("inAppNotifications")
                ? Boolean.TRUE.equals(payload.get("inAppNotifications")) : true;

        notificationService.updatePreferences(userOpt.get().getId(), emailEnabled, smsEnabled, inAppEnabled);

        return ResponseEntity.ok(ApiResponse.success("Notification preferences saved successfully", payload));
    }
}
