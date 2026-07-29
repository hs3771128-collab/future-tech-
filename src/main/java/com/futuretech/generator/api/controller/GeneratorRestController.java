package com.futuretech.generator.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.application.RegionService;
import com.futuretech.generator.domain.Lead;
import com.futuretech.generator.domain.LeadSource;
import com.futuretech.generator.domain.LeadStatus;
import com.futuretech.generator.domain.Region;
import com.futuretech.shared.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api/generator")
@PreAuthorize("hasRole('LEAD_GENERATOR')")
public class GeneratorRestController {

    private static final Logger log = LoggerFactory.getLogger(GeneratorRestController.class);

    private final LeadService leadService;
    private final RegionService regionService;
    private final UserRepository userRepository;

    public GeneratorRestController(LeadService leadService, RegionService regionService,
                                   UserRepository userRepository) {
        this.leadService = leadService;
        this.regionService = regionService;
        this.userRepository = userRepository;
    }

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + auth.getName()));
    }

    @GetMapping("/leads")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getMyLeads(Authentication auth) {
        try {
            User user = getCurrentUser(auth);
            List<Lead> leads = leadService.getLeadsByGenerator(user.getId());
            log.info("Generator {} fetched {} leads", user.getEmail(), leads.size());
            List<Map<String, Object>> list = leads.stream().map(this::toLeadMap).toList();
            return ResponseEntity.ok(ApiResponse.success("Leads retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch leads for generator {}: {}", auth.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch leads"));
        }
    }

    @GetMapping("/leads/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLead(@PathVariable UUID id) {
        try {
            Lead lead = leadService.getLead(id);
            return ResponseEntity.ok(ApiResponse.success("Lead retrieved", toLeadMap(lead)));
        } catch (IllegalArgumentException e) {
            log.warn("Lead not found: {}", id);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error fetching lead {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch lead"));
        }
    }

    @PostMapping("/leads")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createLead(@RequestBody Map<String, String> body,
                                                                        Authentication auth) {
        String studentName = body.get("studentName");
        if (studentName == null || studentName.isBlank()) {
            log.warn("Lead creation failed: student name is missing");
            return ResponseEntity.badRequest().body(ApiResponse.error("Student name is required"));
        }
        try {
            User user = getCurrentUser(auth);
            UUID regionId = body.containsKey("regionId") && !body.get("regionId").isBlank()
                    ? UUID.fromString(body.get("regionId")) : null;
            Lead lead = leadService.createLead(
                    studentName, body.get("fatherName"), body.get("phone"), body.get("email"),
                    body.get("cnic"), body.get("collegeName"), body.get("collegeClass"),
                    body.get("city"), body.get("interestedProgram"),
                    LeadSource.FIELD_COLLECTION, body.get("sourceDetail"),
                    body.get("notes"), user.getId(), regionId);
            log.info("Lead created by {}: {} (id={})", user.getEmail(), studentName, lead.getId());
            return ResponseEntity.ok(ApiResponse.success("Lead created", toLeadMap(lead)));
        } catch (IllegalArgumentException e) {
            log.warn("Lead creation failed for {}: {}", studentName, e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("Unexpected error creating lead {}: {}", studentName, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to create lead"));
        }
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardStats(Authentication auth) {
        try {
            User user = getCurrentUser(auth);
            List<Lead> myLeads = leadService.getLeadsByGenerator(user.getId());
            LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
            LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
            long todayCount = leadService.getLeadCountByGeneratedBetween(user.getId(), todayStart, todayEnd);

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalLeads", myLeads.size());
            stats.put("todayLeads", todayCount);
            stats.put("newLeads", myLeads.stream().filter(l -> l.getStatus() == LeadStatus.NEW).count());
            stats.put("convertedLeads", myLeads.stream().filter(l -> l.getStatus() == LeadStatus.CONVERTED).count());
            log.debug("Dashboard stats for generator {}: total={}, today={}", user.getEmail(), myLeads.size(), todayCount);
            return ResponseEntity.ok(ApiResponse.success("Dashboard stats retrieved", stats));
        } catch (Exception e) {
            log.error("Failed to get dashboard stats for {}: {}", auth.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to load dashboard stats"));
        }
    }

    @GetMapping("/regions")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getRegions() {
        try {
            List<Region> regions = regionService.getAllRegions().stream()
                    .filter(Region::isActive).toList();
            log.debug("Regions fetched: {} active regions", regions.size());
            List<Map<String, Object>> list = regions.stream().map(r -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", r.getId().toString());
                m.put("regionName", r.getRegionName());
                m.put("territory", r.getTerritory());
                m.put("assignedToName", r.getAssignedTo() != null ? r.getAssignedTo().getUsername() : null);
                return m;
            }).toList();
            return ResponseEntity.ok(ApiResponse.success("Regions retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch regions: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch regions"));
        }
    }

    private Map<String, Object> toLeadMap(Lead lead) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", lead.getId().toString());
        m.put("studentName", lead.getStudentName());
        m.put("fatherName", lead.getFatherName());
        m.put("phone", lead.getPhone());
        m.put("email", lead.getEmail());
        m.put("cnic", lead.getCnic());
        m.put("collegeName", lead.getCollegeName());
        m.put("collegeClass", lead.getCollegeClass());
        m.put("city", lead.getCity());
        m.put("interestedProgram", lead.getInterestedProgram());
        m.put("source", lead.getSource().name());
        m.put("status", lead.getStatus().name());
        m.put("assignedToName", lead.getAssignedTo() != null ? lead.getAssignedTo().getUsername() : null);
        m.put("regionName", lead.getRegion() != null ? lead.getRegion().getRegionName() : null);
        m.put("createdAt", lead.getCreatedAt() != null ? lead.getCreatedAt().toString() : null);
        return m;
    }
}
