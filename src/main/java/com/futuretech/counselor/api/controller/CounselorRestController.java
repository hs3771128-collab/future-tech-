package com.futuretech.counselor.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.counselor.application.FollowUpService;
import com.futuretech.counselor.application.TargetService;
import com.futuretech.counselor.domain.FollowUp;
import com.futuretech.counselor.domain.FollowUpType;
import com.futuretech.counselor.domain.Target;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.domain.Lead;
import com.futuretech.generator.domain.LeadStatus;
import com.futuretech.shared.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/counselor")
@PreAuthorize("hasRole('ADMISSION_COUNSELOR')")
public class CounselorRestController {

    private static final Logger log = LoggerFactory.getLogger(CounselorRestController.class);

    private final LeadService leadService;
    private final FollowUpService followUpService;
    private final TargetService targetService;
    private final UserRepository userRepository;

    public CounselorRestController(LeadService leadService, FollowUpService followUpService,
                                   TargetService targetService, UserRepository userRepository) {
        this.leadService = leadService;
        this.followUpService = followUpService;
        this.targetService = targetService;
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
            List<Lead> leads = leadService.getLeadsByCounselor(user.getId());
            log.info("Counselor {} fetched {} assigned leads", user.getEmail(), leads.size());
            List<Map<String, Object>> list = leads.stream().map(this::toLeadMap).toList();
            return ResponseEntity.ok(ApiResponse.success("Leads retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch leads for counselor {}: {}", auth.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch leads"));
        }
    }

    @GetMapping("/leads/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLead(@PathVariable UUID id) {
        try {
            Lead lead = leadService.getLead(id);
            Map<String, Object> m = toLeadMap(lead);
            m.put("followUps", followUpService.getFollowUpsByLead(id).stream().map(this::toFollowUpMap).toList());
            return ResponseEntity.ok(ApiResponse.success("Lead retrieved", m));
        } catch (IllegalArgumentException e) {
            log.warn("Lead not found: {}", id);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error fetching lead {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch lead"));
        }
    }

    @PatchMapping("/leads/{id}/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateStatus(@PathVariable UUID id,
                                                                          @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null) {
            log.warn("Status update failed: status field missing for lead {}", id);
            return ResponseEntity.badRequest().body(ApiResponse.error("Status is required"));
        }
        try {
            Lead lead = leadService.updateLeadStatus(id, LeadStatus.valueOf(status.toUpperCase()));
            log.info("Lead {} status updated to {}", id, status);
            return ResponseEntity.ok(ApiResponse.success("Status updated", toLeadMap(lead)));
        } catch (IllegalArgumentException e) {
            log.warn("Invalid status '{}' for lead {}: {}", status, id, e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid status: " + status));
        } catch (Exception e) {
            log.error("Error updating status for lead {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to update status"));
        }
    }

    @GetMapping("/followups")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getFollowUps(Authentication auth) {
        try {
            User user = getCurrentUser(auth);
            List<FollowUp> followUps = followUpService.getFollowUpsByCounselor(user.getId());
            log.debug("Counselor {} fetched {} follow-ups", user.getEmail(), followUps.size());
            List<Map<String, Object>> list = followUps.stream().map(this::toFollowUpMap).toList();
            return ResponseEntity.ok(ApiResponse.success("Follow-ups retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch follow-ups for {}: {}", auth.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch follow-ups"));
        }
    }

    @PostMapping("/followups")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createFollowUp(@RequestBody Map<String, String> body,
                                                                            Authentication auth) {
        try {
            User user = getCurrentUser(auth);
            UUID leadId = UUID.fromString(body.get("leadId"));
            String type = body.get("followUpType");
            if (type == null) {
                log.warn("Follow-up creation failed: type missing for lead {}", leadId);
                return ResponseEntity.badRequest().body(ApiResponse.error("Follow-up type is required"));
            }
            String notes = body.get("notes");
            String outcome = body.get("outcome");
            LocalDate nextDate = body.containsKey("nextFollowUpDate") && !body.get("nextFollowUpDate").isBlank()
                    ? LocalDate.parse(body.get("nextFollowUpDate")) : null;
            FollowUp followUp = followUpService.addFollowUp(leadId, user.getId(),
                    FollowUpType.valueOf(type.toUpperCase()), notes, outcome, nextDate);
            log.info("Follow-up created for lead {} by {}: type={}", leadId, user.getEmail(), type);
            return ResponseEntity.ok(ApiResponse.success("Follow-up created", toFollowUpMap(followUp)));
        } catch (IllegalArgumentException e) {
            log.warn("Follow-up creation failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } catch (Exception e) {
            log.error("Unexpected error creating follow-up: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to create follow-up"));
        }
    }

    @GetMapping("/targets")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getTargets(Authentication auth) {
        try {
            User user = getCurrentUser(auth);
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            List<Target> targets = targetService.getTargetsForUser(user.getId(), month);
            log.debug("Counselor {} fetched {} targets for {}", user.getEmail(), targets.size(), month);
            List<Map<String, Object>> list = targets.stream().map(t -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", t.getId().toString());
                m.put("targetType", t.getTargetType().name());
                m.put("targetCount", t.getTargetCount());
                m.put("achievedCount", t.getAchievedCount());
                m.put("month", t.getMonth());
                return m;
            }).toList();
            return ResponseEntity.ok(ApiResponse.success("Targets retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch targets for {}: {}", auth.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch targets"));
        }
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardStats(Authentication auth) {
        try {
            User user = getCurrentUser(auth);
            List<Lead> assignedLeads = leadService.getLeadsByCounselor(user.getId());
            long converted = leadService.getConversionCount(user.getId());
            String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            List<Target> targets = targetService.getTargetsForUser(user.getId(), month);

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("assignedLeads", assignedLeads.size());
            stats.put("newLeads", assignedLeads.stream().filter(l -> l.getStatus() == LeadStatus.NEW).count());
            stats.put("contactedLeads", assignedLeads.stream().filter(l -> l.getStatus() == LeadStatus.CONTACTED).count());
            stats.put("convertedLeads", converted);
            stats.put("pendingFollowUps", followUpService.getTodayFollowUps(user.getId()).size());
            stats.put("monthlyTargets", targets.size());
            log.info("Dashboard stats for counselor {}: assigned={}, converted={}", user.getEmail(), assignedLeads.size(), converted);
            return ResponseEntity.ok(ApiResponse.success("Dashboard stats retrieved", stats));
        } catch (Exception e) {
            log.error("Failed to get dashboard stats for {}: {}", auth.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to load dashboard stats"));
        }
    }

    private Map<String, Object> toLeadMap(Lead lead) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", lead.getId().toString());
        m.put("studentName", lead.getStudentName());
        m.put("phone", lead.getPhone());
        m.put("email", lead.getEmail());
        m.put("city", lead.getCity());
        m.put("interestedProgram", lead.getInterestedProgram());
        m.put("source", lead.getSource().name());
        m.put("status", lead.getStatus().name());
        m.put("assignedToName", lead.getAssignedTo() != null ? lead.getAssignedTo().getUsername() : null);
        m.put("regionName", lead.getRegion() != null ? lead.getRegion().getRegionName() : null);
        m.put("createdAt", lead.getCreatedAt() != null ? lead.getCreatedAt().toString() : null);
        return m;
    }

    private Map<String, Object> toFollowUpMap(FollowUp f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId().toString());
        m.put("leadId", f.getLead().getId().toString());
        m.put("leadName", f.getLead().getStudentName());
        m.put("followUpType", f.getFollowUpType().name());
        m.put("notes", f.getNotes());
        m.put("outcome", f.getOutcome());
        m.put("nextFollowUpDate", f.getNextFollowUpDate() != null ? f.getNextFollowUpDate().toString() : null);
        m.put("createdAt", f.getCreatedAt() != null ? f.getCreatedAt().toString() : null);
        return m;
    }
}
