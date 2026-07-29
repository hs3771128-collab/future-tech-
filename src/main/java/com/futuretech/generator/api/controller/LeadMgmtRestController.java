package com.futuretech.generator.api.controller;

import com.futuretech.generator.api.dto.*;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.application.RegionService;
import com.futuretech.generator.domain.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/leadmgmt")
@PreAuthorize("hasAuthority('student:write')")
public class LeadMgmtRestController {

    private final LeadService leadService;
    private final RegionService regionService;

    public LeadMgmtRestController(LeadService leadService, RegionService regionService) {
        this.leadService = leadService;
        this.regionService = regionService;
    }

    @GetMapping("/leads")
    public ResponseEntity<List<LeadResponse>> getAllLeads() {
        return ResponseEntity.ok(leadService.getAllLeads().stream().map(LeadResponse::from).toList());
    }

    @GetMapping("/leads/unassigned")
    public ResponseEntity<List<LeadResponse>> getUnassignedLeads() {
        return ResponseEntity.ok(leadService.getUnassignedLeads().stream().map(LeadResponse::from).toList());
    }

    @GetMapping("/leads/{id}")
    public ResponseEntity<LeadResponse> getLead(@PathVariable UUID id) {
        return ResponseEntity.ok(LeadResponse.from(leadService.getLead(id)));
    }

    @PostMapping("/leads")
    public ResponseEntity<LeadResponse> createLead(@Valid @RequestBody LeadRequest request) {
        var lead = leadService.createLead(
                request.getStudentName(), request.getFatherName(), request.getPhone(),
                request.getEmail(), request.getCnic(),
                request.getCollegeName(), request.getCollegeClass(),
                request.getCity(), request.getInterestedProgram(),
                LeadSource.valueOf(request.getSource() != null ? request.getSource().toUpperCase() : "FIELD_COLLECTION"),
                request.getSourceDetail(), request.getNotes(),
                request.getAssignedToId(), request.getRegionId());
        return ResponseEntity.ok(LeadResponse.from(lead));
    }

    @PutMapping("/leads/{id}")
    public ResponseEntity<LeadResponse> updateLead(@PathVariable UUID id, @Valid @RequestBody LeadRequest request) {
        var lead = leadService.updateLead(id, request.getStudentName(), request.getFatherName(),
                request.getPhone(), request.getEmail(), request.getCnic(),
                request.getCollegeName(), request.getCollegeClass(),
                request.getCity(), request.getInterestedProgram(), request.getNotes(),
                request.getAssignedToId(), request.getRegionId());
        return ResponseEntity.ok(LeadResponse.from(lead));
    }

    @PatchMapping("/leads/{id}/status")
    public ResponseEntity<LeadResponse> updateStatus(@PathVariable UUID id,
                                                     @Valid @RequestBody StatusUpdateRequest request) {
        return ResponseEntity.ok(LeadResponse.from(
                leadService.updateLeadStatus(id, LeadStatus.valueOf(request.getStatus().toUpperCase()))));
    }

    @PatchMapping("/leads/{id}/assign")
    public ResponseEntity<LeadResponse> assignLead(@PathVariable UUID id,
                                                   @Valid @RequestBody AssignRequest request) {
        return ResponseEntity.ok(LeadResponse.from(leadService.assignLead(id, request.getCounselorId())));
    }

    @DeleteMapping("/leads/{id}")
    public ResponseEntity<Void> deleteLead(@PathVariable UUID id) {
        leadService.deleteLead(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/leads/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", leadService.getLeadCount());
        stats.put("new", leadService.getLeadCountByStatus(LeadStatus.NEW));
        stats.put("assigned", leadService.getLeadCountByStatus(LeadStatus.ASSIGNED));
        stats.put("contacted", leadService.getLeadCountByStatus(LeadStatus.CONTACTED));
        stats.put("followUpScheduled", leadService.getLeadCountByStatus(LeadStatus.FOLLOW_UP_SCHEDULED));
        stats.put("visitedCampus", leadService.getLeadCountByStatus(LeadStatus.VISITED_CAMPUS));
        stats.put("converted", leadService.getLeadCountByStatus(LeadStatus.CONVERTED));
        stats.put("lost", leadService.getLeadCountByStatus(LeadStatus.LOST));
        stats.put("fieldCollection", leadService.getLeadCountBySource(LeadSource.FIELD_COLLECTION));
        stats.put("websiteInquiry", leadService.getLeadCountBySource(LeadSource.WEBSITE_INQUIRY));
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/regions")
    public ResponseEntity<List<Region>> getAllRegions() {
        return ResponseEntity.ok(regionService.getAllRegions());
    }

    @PostMapping("/regions")
    public ResponseEntity<Region> createRegion(@Valid @RequestBody RegionRequest request) {
        return ResponseEntity.ok(regionService.createRegion(
                request.getRegionName(), request.getTerritory(), request.getAssignedToId()));
    }

    @PutMapping("/regions/{id}")
    public ResponseEntity<Region> updateRegion(@PathVariable UUID id, @Valid @RequestBody RegionRequest request) {
        return ResponseEntity.ok(regionService.updateRegion(id,
                request.getRegionName(), request.getTerritory(), true, request.getAssignedToId()));
    }

    @DeleteMapping("/regions/{id}")
    public ResponseEntity<Void> deleteRegion(@PathVariable UUID id) {
        regionService.deleteRegion(id);
        return ResponseEntity.noContent().build();
    }
}
