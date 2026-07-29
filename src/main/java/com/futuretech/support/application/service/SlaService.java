package com.futuretech.support.application.service;

import com.futuretech.support.domain.entity.SlaPolicy;
import com.futuretech.support.domain.entity.TicketSla;
import com.futuretech.support.infrastructure.persistence.SlaPolicyRepository;
import com.futuretech.support.infrastructure.persistence.TicketSlaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class SlaService {

    private final SlaPolicyRepository slaPolicyRepository;
    private final TicketSlaRepository ticketSlaRepository;

    public SlaService(SlaPolicyRepository slaPolicyRepository, TicketSlaRepository ticketSlaRepository) {
        this.slaPolicyRepository = slaPolicyRepository;
        this.ticketSlaRepository = ticketSlaRepository;
    }

    @Transactional
    public void createSlaForTicket(UUID ticketId, String priority) {
        Optional<SlaPolicy> policy = slaPolicyRepository.findByPriority(priority);
        if (policy.isEmpty()) return;

        TicketSla sla = TicketSla.builder()
                .ticketId(ticketId)
                .slaPolicyId(policy.get().getId())
                .build();
        ticketSlaRepository.save(sla);
    }

    @Transactional
    public void markResponded(UUID ticketId) {
        ticketSlaRepository.findByTicketId(ticketId).ifPresent(sla -> {
            sla.setRespondedAt(LocalDateTime.now());
            ticketSlaRepository.save(sla);
        });
    }

    @Transactional
    public void markResolved(UUID ticketId) {
        ticketSlaRepository.findByTicketId(ticketId).ifPresent(sla -> {
            sla.setResolvedAt(LocalDateTime.now());
            ticketSlaRepository.save(sla);
        });
    }

    public void checkBreaches() {
        LocalDateTime now = LocalDateTime.now();

        for (TicketSla sla : ticketSlaRepository.findPendingResponse()) {
            SlaPolicy policy = slaPolicyRepository.findById(sla.getSlaPolicyId()).orElse(null);
            if (policy != null && sla.getCreatedAt().plusHours(policy.getResponseHours()).isBefore(now)) {
                sla.setBreachedResponse(true);
                ticketSlaRepository.save(sla);
            }
        }

        for (TicketSla sla : ticketSlaRepository.findPendingResolution()) {
            SlaPolicy policy = slaPolicyRepository.findById(sla.getSlaPolicyId()).orElse(null);
            if (policy != null && sla.getCreatedAt().plusHours(policy.getResolutionHours()).isBefore(now)) {
                sla.setBreachedResolution(true);
                ticketSlaRepository.save(sla);
            }
        }
    }

    public Optional<TicketSla> getSlaForTicket(UUID ticketId) {
        return ticketSlaRepository.findByTicketId(ticketId);
    }

    @Transactional
    public void initializeDefaultPolicies() {
        if (slaPolicyRepository.count() == 0) {
            slaPolicyRepository.save(SlaPolicy.builder().priority("CRITICAL").responseHours(1).resolutionHours(4).build());
            slaPolicyRepository.save(SlaPolicy.builder().priority("HIGH").responseHours(2).resolutionHours(8).build());
            slaPolicyRepository.save(SlaPolicy.builder().priority("MEDIUM").responseHours(4).resolutionHours(24).build());
            slaPolicyRepository.save(SlaPolicy.builder().priority("LOW").responseHours(8).resolutionHours(48).build());
        }
    }
}
