package com.futuretech.counselor.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.counselor.api.dto.TargetRequest;
import com.futuretech.counselor.application.TargetService;
import com.futuretech.counselor.domain.Target;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.domain.LeadStatus;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/crm")
@PreAuthorize("hasAuthority('student:write')")
public class CrmRestController {

    private final LeadService leadService;
    private final TargetService targetService;
    private final UserRepository userRepository;

    public CrmRestController(LeadService leadService, TargetService targetService, UserRepository userRepository) {
        this.leadService = leadService;
        this.targetService = targetService;
        this.userRepository = userRepository;
    }

    @GetMapping("/targets")
    public ResponseEntity<List<Target>> getAllTargets() {
        return ResponseEntity.ok(targetService.getAllTargets());
    }

    @PostMapping("/targets")
    public ResponseEntity<Target> createTarget(@Valid @RequestBody TargetRequest request) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User admin = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Admin not found: " + email));
        return ResponseEntity.ok(targetService.createOrUpdateTarget(
                request.getUserId(),
                Target.TargetType.valueOf(request.getTargetType().toUpperCase()),
                request.getMonth(), request.getTargetCount(), admin.getId()));
    }

    @DeleteMapping("/targets/{id}")
    public ResponseEntity<Void> deleteTarget(@PathVariable UUID id) {
        targetService.deleteTarget(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reports/pipeline")
    public ResponseEntity<Map<String, Object>> getPipeline() {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("new", leadService.getLeadCountByStatus(LeadStatus.NEW));
        report.put("assigned", leadService.getLeadCountByStatus(LeadStatus.ASSIGNED));
        report.put("contacted", leadService.getLeadCountByStatus(LeadStatus.CONTACTED));
        report.put("followUpScheduled", leadService.getLeadCountByStatus(LeadStatus.FOLLOW_UP_SCHEDULED));
        report.put("visitedCampus", leadService.getLeadCountByStatus(LeadStatus.VISITED_CAMPUS));
        report.put("converted", leadService.getLeadCountByStatus(LeadStatus.CONVERTED));
        report.put("lost", leadService.getLeadCountByStatus(LeadStatus.LOST));
        return ResponseEntity.ok(report);
    }

    @GetMapping("/reports/generator-performance")
    public ResponseEntity<List<Map<String, Object>>> getGeneratorPerformance() {
        List<Map<String, Object>> list = new ArrayList<>();
        var generators = leadService.getAllLeads().stream()
                .map(l -> l.getGeneratedBy()).filter(u -> u != null).distinct().toList();
        for (var g : generators) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", g.getId());
            entry.put("name", g.getUsername());
            entry.put("totalLeads", leadService.getLeadCountByGenerator(g.getId()));
            list.add(entry);
        }
        return ResponseEntity.ok(list);
    }

    @GetMapping("/reports/counselor-performance")
    public ResponseEntity<List<Map<String, Object>>> getCounselorPerformance() {
        List<Map<String, Object>> list = new ArrayList<>();
        var counselors = leadService.getAllLeads().stream()
                .map(l -> l.getAssignedTo()).filter(u -> u != null).distinct().toList();
        for (var c : counselors) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", c.getId());
            entry.put("name", c.getUsername());
            entry.put("assignedLeads", leadService.getLeadCountByCounselor(c.getId()));
            entry.put("conversions", leadService.getConversionCount(c.getId()));
            list.add(entry);
        }
        return ResponseEntity.ok(list);
    }
}
