package com.futuretech.support.infrastructure.scheduler;

import com.futuretech.support.application.service.SlaService;
import com.futuretech.notification.application.event.NotificationEvent;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.support.domain.entity.Ticket;
import com.futuretech.support.domain.entity.TicketSla;
import com.futuretech.support.infrastructure.persistence.TicketRepository;
import com.futuretech.support.infrastructure.persistence.TicketSlaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EscalationScheduler {

    private static final Logger log = LoggerFactory.getLogger(EscalationScheduler.class);

    private final SlaService slaService;
    private final TicketSlaRepository ticketSlaRepository;
    private final TicketRepository ticketRepository;
    private final ApplicationEventPublisher eventPublisher;

    public EscalationScheduler(SlaService slaService, TicketSlaRepository ticketSlaRepository,
                                TicketRepository ticketRepository, ApplicationEventPublisher eventPublisher) {
        this.slaService = slaService;
        this.ticketSlaRepository = ticketSlaRepository;
        this.ticketRepository = ticketRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelay = 300000)
    @Transactional
    public void checkSlaBreaches() {
        log.debug("Checking SLA breaches...");
        slaService.checkBreaches();
    }

    @Scheduled(fixedDelay = 600000)
    @Transactional
    public void escalateStaleTickets() {
        log.debug("Checking stale tickets for escalation...");
        for (TicketSla sla : ticketSlaRepository.findPendingResolution()) {
            if (sla.isBreachedResponse() || sla.isBreachedResolution()) {
                Ticket ticket = ticketRepository.findById(sla.getTicketId()).orElse(null);
                if (ticket != null && ticket.getAssignedTo() != null) {
                    eventPublisher.publishEvent(new NotificationEvent(
                            ticket.getAssignedTo(), "SLA Breach: " + ticket.getSubject(),
                            "Ticket has breached SLA. Please prioritize.",
                            NotificationType.HELPDESK,
                            "/helpdesk/tickets/" + ticket.getId(),
                            "TICKET", ticket.getId()
                    ));
                }
            }
        }
    }
}
