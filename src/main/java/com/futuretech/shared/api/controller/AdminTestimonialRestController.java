package com.futuretech.shared.api.controller;

import com.futuretech.counselor.application.TestimonialService;
import com.futuretech.counselor.domain.Testimonial;
import com.futuretech.shared.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/testimonials")
@PreAuthorize("hasAuthority('user:write')")
public class AdminTestimonialRestController {

    private final TestimonialService testimonialService;

    public AdminTestimonialRestController(TestimonialService testimonialService) {
        this.testimonialService = testimonialService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAllTestimonials() {
        List<Testimonial> testimonials = testimonialService.getAllTestimonials();
        List<Map<String, Object>> list = testimonials.stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId().toString());
            m.put("studentName", t.getStudentName());
            m.put("role", t.getRole());
            m.put("quote", t.getQuote());
            m.put("starRating", t.getStarRating());
            m.put("initials", t.getInitials());
            m.put("sortOrder", t.getSortOrder());
            m.put("active", t.isActive());
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success("Testimonials retrieved", list));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> createTestimonial(@RequestBody Map<String, String> body) {
        String studentName = body.get("studentName");
        if (studentName == null || studentName.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Student name is required"));
        }
        Testimonial testimonial = testimonialService.createTestimonial(
                studentName,
                body.get("role"),
                body.get("quote"),
                Integer.parseInt(body.getOrDefault("starRating", "5")),
                body.get("initials"),
                Integer.parseInt(body.getOrDefault("sortOrder", "0"))
        );
        Map<String, Object> result = new HashMap<>();
        result.put("id", testimonial.getId().toString());
        return ResponseEntity.ok(ApiResponse.success("Testimonial created", result));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> updateTestimonial(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        try {
            testimonialService.updateTestimonial(id,
                    (String) body.get("studentName"),
                    (String) body.get("role"),
                    (String) body.get("quote"),
                    Integer.parseInt(String.valueOf(body.getOrDefault("starRating", "5"))),
                    (String) body.get("initials"),
                    Integer.parseInt(String.valueOf(body.getOrDefault("sortOrder", "0"))),
                    Boolean.parseBoolean(String.valueOf(body.getOrDefault("active", "true")))
            );
            return ResponseEntity.ok(ApiResponse.success("Testimonial updated", null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTestimonial(@PathVariable UUID id) {
        try {
            testimonialService.deleteTestimonial(id);
            return ResponseEntity.ok(ApiResponse.success("Testimonial deleted", null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
