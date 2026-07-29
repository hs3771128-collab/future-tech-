package com.futuretech.shared.utils;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class StudentOwnershipChecker {

    private final UserRepository userRepository;
    private final StudentService studentService;

    public StudentOwnershipChecker(UserRepository userRepository, StudentService studentService) {
        this.userRepository = userRepository;
        this.studentService = studentService;
    }

    public void requireOwnership(UUID studentId, String... bypassAuthorities) {
        if (bypassAuthorities.length > 0 && SecurityUtils.hasAnyAuthority(bypassAuthorities)) {
            return;
        }
        String email = SecurityUtils.getCurrentUsername();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccessDeniedException("Access Denied: User not found"));
        Student student = studentService.getStudentByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Access Denied: Student profile not found"));
        if (!student.getId().equals(studentId)) {
            throw new AccessDeniedException("Access Denied: You do not own this resource.");
        }
    }

    public Student resolveCurrentStudent() {
        String email = SecurityUtils.getCurrentUsername();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccessDeniedException("Access Denied: User not found"));
        return studentService.getStudentByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Access Denied: Student profile not found"));
    }
}
