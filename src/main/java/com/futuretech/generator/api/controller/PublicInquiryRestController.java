package com.futuretech.generator.api.controller;

import com.futuretech.generator.api.dto.InquiryRequest;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.domain.LeadSource;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/public/inquiry")
public class PublicInquiryRestController {

    private static final Logger log = LoggerFactory.getLogger(PublicInquiryRestController.class);
    private final LeadService leadService;

    public PublicInquiryRestController(LeadService leadService) {
        this.leadService = leadService;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> submitInquiry(@Valid @RequestBody InquiryRequest request) {
        log.info("Public inquiry received from {}", request.getStudentName());
        leadService.createLead(
                request.getStudentName(), request.getFatherName(), request.getPhone(),
                request.getEmail(), null, request.getCollegeName(), request.getCollegeClass(),
                request.getCity(), request.getInterestedProgram(),
                LeadSource.WEBSITE_INQUIRY, request.getSourceDetail(),
                request.getNotes(), null, null
        );
        return ResponseEntity.ok(Map.of("message", "Thank you! Our counselor will contact you soon."));
    }
}
