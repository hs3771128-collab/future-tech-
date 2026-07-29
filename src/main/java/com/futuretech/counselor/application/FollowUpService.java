package com.futuretech.counselor.application;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.counselor.domain.FollowUp;
import com.futuretech.counselor.domain.FollowUpType;
import com.futuretech.counselor.infrastructure.persistence.FollowUpRepository;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.domain.Lead;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FollowUpService {

    private final FollowUpRepository followUpRepository;
    private final LeadService leadService;
    private final UserRepository userRepository;

    public FollowUpService(FollowUpRepository followUpRepository, LeadService leadService,
                           UserRepository userRepository) {
        this.followUpRepository = followUpRepository;
        this.leadService = leadService;
        this.userRepository = userRepository;
    }

    public FollowUp addFollowUp(UUID leadId, UUID counselorId, FollowUpType followUpType,
                                String notes, String outcome, LocalDate nextFollowUpDate) {
        Lead lead = leadService.getLead(leadId);
        User counselor = userRepository.findById(counselorId)
                .orElseThrow(() -> new IllegalArgumentException("Counselor not found: " + counselorId));
        FollowUp followUp = FollowUp.builder()
                .lead(lead).counselor(counselor).followUpType(followUpType)
                .notes(notes).outcome(outcome).nextFollowUpDate(nextFollowUpDate)
                .build();
        return followUpRepository.save(followUp);
    }

    public List<FollowUp> getFollowUpsByLead(UUID leadId) {
        return followUpRepository.findByLeadIdOrderByCreatedAtDesc(leadId);
    }

    public List<FollowUp> getFollowUpsByCounselor(UUID counselorId) {
        return followUpRepository.findByCounselorIdOrderByCreatedAtDesc(counselorId);
    }

    public List<FollowUp> getTodayFollowUps(UUID counselorId) {
        return followUpRepository.findByNextFollowUpDateAndCounselorIdOrderByCreatedAtAsc(LocalDate.now(), counselorId);
    }

    public List<FollowUp> getOverdueFollowUps() {
        return followUpRepository.findByNextFollowUpDateBeforeAndNextFollowUpDateIsNotNull(LocalDate.now());
    }
}
