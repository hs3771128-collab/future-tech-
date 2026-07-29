package com.futuretech.support.application.service;

import com.futuretech.support.api.dto.DashboardChartsDTO;
import com.futuretech.support.api.dto.DashboardChartsDTO.StaffWorkloadDTO;
import com.futuretech.support.domain.entity.Ticket;
import com.futuretech.support.infrastructure.persistence.TicketRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class HelpdeskDashboardService {

    private final TicketRepository ticketRepository;

    public HelpdeskDashboardService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public DashboardChartsDTO getChartsData() {
        List<Ticket> tickets = ticketRepository.findAll();

        Map<String, Long> ticketsByStatus = tickets.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getStatus() != null ? t.getStatus() : "UNKNOWN",
                        LinkedHashMap::new,
                        Collectors.counting()
                ));

        Map<String, Long> ticketsByPriority = tickets.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getPriority() != null ? t.getPriority() : "UNKNOWN",
                        LinkedHashMap::new,
                        Collectors.counting()
                ));

        LocalDate today = LocalDate.now();
        List<String> dailyLabels = new ArrayList<>();
        List<Long> dailyCounts = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            dailyLabels.add(day.toString());
            long count = tickets.stream()
                    .filter(t -> t.getCreatedAt() != null && t.getCreatedAt().toLocalDate().equals(day))
                    .count();
            dailyCounts.add(count);
        }

        List<StaffWorkloadDTO> staffWorkload = new ArrayList<>();

        long slaBreachedCount = 0;
        long slaAtRiskCount = 0;
        long slaMetCount = tickets.size() - slaBreachedCount - slaAtRiskCount;

        return new DashboardChartsDTO(
                ticketsByStatus,
                ticketsByPriority,
                dailyLabels,
                dailyCounts,
                staffWorkload,
                slaBreachedCount,
                slaAtRiskCount,
                slaMetCount
        );
    }

    public long getActiveTicketCountForUser(UUID userId) {
        return ticketRepository.findByAssignedToAndStatusNot(
                userId,
                "CLOSED"
        ).size();
    }
}
