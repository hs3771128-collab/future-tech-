package com.futuretech.generator.application;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.generator.domain.*;
import com.futuretech.generator.infrastructure.persistence.LeadRepository;
import com.futuretech.notification.application.NotificationService;
import com.futuretech.notification.domain.NotificationType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class LeadService {

    private static final Logger log = LoggerFactory.getLogger(LeadService.class);

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final RegionService regionService;
    private final NotificationService notificationService;

    public LeadService(LeadRepository leadRepository, UserRepository userRepository,
                       RegionService regionService, NotificationService notificationService) {
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
        this.regionService = regionService;
        this.notificationService = notificationService;
    }

    public List<Lead> getAllLeads() {
        return leadRepository.findAllByOrderByCreatedAtDesc();
    }

    public Lead getLead(UUID id) {
        return leadRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lead not found: " + id));
    }

    public Lead createLead(String studentName, String fatherName, String phone, String email, String cnic,
                           String collegeName, String collegeClass, String city, String interestedProgram,
                           LeadSource source, String sourceDetail, String notes, UUID generatedById, UUID regionId) {
        Lead.LeadBuilder builder = Lead.builder()
                .studentName(studentName).fatherName(fatherName).phone(phone).email(email).cnic(cnic)
                .collegeName(collegeName).collegeClass(collegeClass).city(city)
                .interestedProgram(interestedProgram).source(source).sourceDetail(sourceDetail)
                .notes(notes).status(LeadStatus.NEW);
        if (generatedById != null) {
            builder.generatedBy(userRepository.findById(generatedById)
                    .orElseThrow(() -> new IllegalArgumentException("User not found: " + generatedById)));
        }
        if (regionId != null) {
            Region region = regionService.getRegion(regionId);
            builder.region(region);
            if (region.getAssignedTo() != null) {
                User counselor = region.getAssignedTo();
                builder.assignedTo(counselor);
                builder.status(LeadStatus.ASSIGNED);
            }
        }
        Lead lead = leadRepository.save(builder.build());
        if (lead.getAssignedTo() != null) {
            try {
                User counselor = lead.getAssignedTo();
                String location = lead.getCity() != null ? lead.getCity() : lead.getRegion().getRegionName();
                log.info("Creating LEAD notification for counselor {} ({}) about lead '{}' from {}", counselor.getUsername(), counselor.getEmail(), lead.getStudentName(), location);
                notificationService.createNotification(
                        counselor.getId(),
                        "New Lead Assigned",
                        "A new lead " + lead.getStudentName() + " from " + location + " has been assigned to you.",
                        NotificationType.LEAD,
                        "/counselor/leads",
                        "lead",
                        lead.getId()
                );
            } catch (Exception e) {
                log.error("Failed to send notification for lead {}: {}", lead.getId(), e.getMessage());
            }
        }
        return lead;
    }

    public Lead updateLead(UUID id, String studentName, String fatherName, String phone, String email, String cnic,
                           String collegeName, String collegeClass, String city, String interestedProgram,
                           String notes, UUID assignedToId, UUID regionId) {
        Lead lead = getLead(id);
        lead.setStudentName(studentName);
        lead.setFatherName(fatherName);
        lead.setPhone(phone);
        lead.setEmail(email);
        lead.setCnic(cnic);
        lead.setCollegeName(collegeName);
        lead.setCollegeClass(collegeClass);
        lead.setCity(city);
        lead.setInterestedProgram(interestedProgram);
        lead.setNotes(notes);
        if (assignedToId != null) {
            lead.setAssignedTo(userRepository.findById(assignedToId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found: " + assignedToId)));
        }
        if (regionId != null) {
            lead.setRegion(regionService.getRegion(regionId));
        }
        return leadRepository.save(lead);
    }

    public Lead updateLeadStatus(UUID id, LeadStatus status) {
        Lead lead = getLead(id);
        lead.setStatus(status);
        if (status == LeadStatus.CONVERTED && lead.getConvertedAt() == null) {
            lead.setConvertedAt(LocalDateTime.now());
        }
        return leadRepository.save(lead);
    }

    public Lead assignLead(UUID id, UUID counselorId) {
        Lead lead = getLead(id);
        User counselor = userRepository.findById(counselorId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + counselorId));
        lead.setAssignedTo(counselor);
        lead.setStatus(LeadStatus.ASSIGNED);
        return leadRepository.save(lead);
    }

    public void deleteLead(UUID id) {
        leadRepository.deleteById(id);
    }

    public List<Lead> getLeadsByCounselor(UUID counselorId) {
        return leadRepository.findByAssignedToIdOrderByCreatedAtDesc(counselorId);
    }

    public List<Lead> getLeadsByGenerator(UUID generatorId) {
        return leadRepository.findByGeneratedByIdOrderByCreatedAtDesc(generatorId);
    }

    public List<Lead> getLeadsByStatus(LeadStatus status) {
        return leadRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    public List<Lead> getUnassignedLeads() {
        return leadRepository.findByAssignedToIsNullAndStatusOrderByCreatedAtDesc(LeadStatus.NEW);
    }

    public long getLeadCount() {
        return leadRepository.count();
    }

    public long getLeadCountByStatus(LeadStatus status) {
        return leadRepository.countByStatus(status);
    }

    public long getLeadCountByCounselor(UUID counselorId) {
        return leadRepository.countByAssignedToId(counselorId);
    }

    public long getLeadCountByGenerator(UUID generatorId) {
        return leadRepository.countByGeneratedById(generatorId);
    }

    public long getConversionCount(UUID counselorId) {
        return leadRepository.countByAssignedToIdAndStatus(counselorId, LeadStatus.CONVERTED);
    }

    public long getLeadCountBySource(LeadSource source) {
        return leadRepository.countBySource(source);
    }

    public long getLeadCountByGeneratedBetween(UUID generatorId, LocalDateTime start, LocalDateTime end) {
        return leadRepository.countByGeneratedByIdAndCreatedAtBetween(generatorId, start, end);
    }

    public long getLeadCountByCounselorBetween(UUID counselorId, LocalDateTime start, LocalDateTime end) {
        return leadRepository.countByAssignedToIdAndCreatedAtBetween(counselorId, start, end);
    }
}
