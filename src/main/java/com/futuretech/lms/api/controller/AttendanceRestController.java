package com.futuretech.lms.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.lms.application.AttendanceService;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceRestController {

    private final AttendanceService attendanceService;
    private final StudentService studentService;
    private final UserRepository userRepository;

    public AttendanceRestController(AttendanceService attendanceService,
                                    StudentService studentService,
                                    UserRepository userRepository) {
        this.attendanceService = attendanceService;
        this.studentService = studentService;
        this.userRepository = userRepository;
    }

    @PostMapping("/heartbeat")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<Map<String, Object>> heartbeat(@RequestParam UUID lectureId,
                                                          Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Student> studentOpt = resolveCurrentStudent(authentication);
            if (studentOpt.isEmpty()) {
                result.put("recorded", false);
                result.put("error", "Unauthorized");
                return ResponseEntity.status(401).body(result);
            }
            Map<String, Object> response = attendanceService.processHeartbeat(lectureId, studentOpt.get().getId(), null);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            result.put("recorded", false);
            result.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    @GetMapping("/status/{lectureId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<Map<String, Object>> status(@PathVariable UUID lectureId,
                                                       Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Student> studentOpt = resolveCurrentStudent(authentication);
            if (studentOpt.isEmpty()) {
                result.put("recorded", false);
                return ResponseEntity.ok(result);
            }
            result.put("recorded", attendanceService.isAttendanceRecorded(lectureId, studentOpt.get().getId()));
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.put("recorded", false);
            return ResponseEntity.ok(result);
        }
    }

    private Optional<Student> resolveCurrentStudent(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return Optional.empty();
        }
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(authentication.getName());
        return userOpt.flatMap(user -> studentService.getStudentByUserId(user.getId()));
    }
}
