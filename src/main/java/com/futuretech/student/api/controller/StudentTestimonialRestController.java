package com.futuretech.student.api.controller;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.counselor.application.TestimonialService;
import com.futuretech.counselor.domain.Testimonial;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/testimonials")
public class StudentTestimonialRestController {

    private final TestimonialService testimonialService;
    private final StudentService studentService;
    private final UserRepository userRepository;
    private final AcademicsService academicsService;

    public StudentTestimonialRestController(TestimonialService testimonialService,
                                        StudentService studentService,
                                        UserRepository userRepository,
                                        AcademicsService academicsService) {
        this.testimonialService = testimonialService;
        this.studentService = studentService;
        this.userRepository = userRepository;
        this.academicsService = academicsService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitTestimonial(
            @RequestBody Map<String, String> body, Authentication auth) {
        Student student = userRepository.findByEmailIgnoreCase(auth.getName())
                .flatMap(user -> studentService.getStudentByUserId(user.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Student profile not found"));

        String quote = body.get("quote");
        if (quote == null || quote.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Quote is required"));
        }

        int starRating = 5;
        try {
            starRating = Integer.parseInt(body.getOrDefault("starRating", "5"));
        } catch (NumberFormatException ignored) {}

        String role = "Student";
        if (student.getCurrentSemester() != null && student.getAdmittedProgramId() != null) {
            try {
                var program = academicsService.getProgramById(student.getAdmittedProgramId());
                role = program.getProgramCode() + ", Semester " + student.getCurrentSemester();
            } catch (Exception ignored) {}
        }

        boolean alreadyHasActive = testimonialService.getAllTestimonials().stream()
                .anyMatch(t -> student.getId().equals(t.getStudentId()) && t.isActive());
        if (alreadyHasActive) {
            return ResponseEntity.badRequest().body(ApiResponse.error("You already have an approved testimonial"));
        }

        Testimonial testimonial = testimonialService.submitTestimonial(
                student.getId(), student.getName(), role, quote, starRating);

        Map<String, Object> result = Map.of(
                "id", testimonial.getId().toString(),
                "message", "Your testimonial has been submitted for review"
        );
        return ResponseEntity.ok(ApiResponse.success("Testimonial submitted", result));
    }
}
