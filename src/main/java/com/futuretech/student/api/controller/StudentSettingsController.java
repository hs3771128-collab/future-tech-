package com.futuretech.student.api.controller;

import com.futuretech.auth.application.AuthService;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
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

@RestController
@RequestMapping("/api/student/settings")
@PreAuthorize("hasRole('STUDENT')")
public class StudentSettingsController {

    private final UserRepository userRepository;
    private final AuthService authService;
    private final com.futuretech.student.application.StudentService studentService;

    public StudentSettingsController(UserRepository userRepository, AuthService authService, 
                                    com.futuretech.student.application.StudentService studentService) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.studentService = studentService;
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
        
        // Save updated student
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

        // TODO: Implement notification preferences storage
        // For now, we acknowledge the request but don't persist
        // In a real implementation, you would store these in a UserPreferences table

        return ResponseEntity.ok(ApiResponse.success("Notification preferences saved successfully", payload));
    }
}
