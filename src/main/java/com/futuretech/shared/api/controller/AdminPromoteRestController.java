package com.futuretech.shared.api.controller;

import com.futuretech.lms.application.LmsService;
import com.futuretech.shared.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/students")
public class AdminPromoteRestController {

    private final LmsService lmsService;

    public AdminPromoteRestController(LmsService lmsService) {
        this.lmsService = lmsService;
    }

    @PostMapping("/{studentId}/promote")
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<ApiResponse<Boolean>> promoteStudent(@PathVariable UUID studentId) {
        try {
            boolean promoted = lmsService.evaluateAndPromoteStudent(studentId);
            if (promoted) {
                return ResponseEntity.ok(ApiResponse.success("Student promoted to next semester!", true));
            }
            return ResponseEntity.ok(ApiResponse.error("Promotion failed. Ensure all courses have graded final exams with ≥50% score."));
        } catch (Exception e) {
            return ResponseEntity.ok(ApiResponse.error("Error promoting student: " + e.getMessage()));
        }
    }
}
