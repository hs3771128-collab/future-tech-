package com.futuretech.generator.api.dto;

import com.futuretech.generator.domain.Lead;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class LeadResponse {
    private UUID id;
    private String studentName;
    private String fatherName;
    private String phone;
    private String email;
    private String cnic;
    private String collegeName;
    private String collegeClass;
    private String city;
    private String interestedProgram;
    private String source;
    private String sourceDetail;
    private String status;
    private String notes;
    private String assignedToName;
    private UUID assignedToId;
    private String generatedByName;
    private UUID generatedById;
    private String regionName;
    private UUID regionId;
    private LocalDateTime createdAt;
    private LocalDateTime convertedAt;

    public static LeadResponse from(Lead lead) {
        LeadResponse r = new LeadResponse();
        r.setId(lead.getId());
        r.setStudentName(lead.getStudentName());
        r.setFatherName(lead.getFatherName());
        r.setPhone(lead.getPhone());
        r.setEmail(lead.getEmail());
        r.setCnic(lead.getCnic());
        r.setCollegeName(lead.getCollegeName());
        r.setCollegeClass(lead.getCollegeClass());
        r.setCity(lead.getCity());
        r.setInterestedProgram(lead.getInterestedProgram());
        r.setSource(lead.getSource().name());
        r.setSourceDetail(lead.getSourceDetail());
        r.setStatus(lead.getStatus().name());
        r.setNotes(lead.getNotes());
        if (lead.getAssignedTo() != null) {
            r.setAssignedToId(lead.getAssignedTo().getId());
            r.setAssignedToName(lead.getAssignedTo().getUsername());
        }
        if (lead.getGeneratedBy() != null) {
            r.setGeneratedById(lead.getGeneratedBy().getId());
            r.setGeneratedByName(lead.getGeneratedBy().getUsername());
        }
        if (lead.getRegion() != null) {
            r.setRegionId(lead.getRegion().getId());
            r.setRegionName(lead.getRegion().getRegionName());
        }
        r.setCreatedAt(lead.getCreatedAt());
        r.setConvertedAt(lead.getConvertedAt());
        return r;
    }
}
