package com.futuretech.support.application.service;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.notification.application.event.NotificationEvent;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.shared.domain.exception.EntityNotFoundException;
import com.futuretech.support.api.dto.*;
import com.futuretech.support.application.mapper.TicketMapper;
import com.futuretech.support.domain.entity.Ticket;
import com.futuretech.support.domain.entity.TicketAudit;
import com.futuretech.support.domain.entity.TicketComment;
import com.futuretech.support.domain.entity.TicketForwarding;
import com.futuretech.support.domain.enums.TicketCategory;
import com.futuretech.support.domain.enums.TicketPriority;
import com.futuretech.support.domain.enums.TicketStatus;
import com.futuretech.support.infrastructure.persistence.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository commentRepository;
    private final TicketAttachmentRepository attachmentRepository;
    private final TicketAuditRepository auditRepository;
    private final TicketForwardingRepository forwardingRepository;
    private final SlaService slaService;
    private final AuditService auditService;
    private final UserRepository userRepository;
    private final TicketMapper mapper;
    private final ApplicationEventPublisher eventPublisher;


    public TicketService(TicketRepository ticketRepository,
                         TicketForwardingRepository forwardingRepository,
                         TicketCommentRepository commentRepository,
                         TicketAttachmentRepository attachmentRepository,
                         TicketAuditRepository auditRepository,
                         SlaService slaService,
                         AuditService auditService,
                         UserRepository userRepository,
                         TicketMapper mapper,
                         ApplicationEventPublisher eventPublisher) {
        this.ticketRepository = ticketRepository;
        this.forwardingRepository = forwardingRepository;
        this.commentRepository = commentRepository;
        this.attachmentRepository = attachmentRepository;
        this.auditRepository = auditRepository;
        this.slaService = slaService;
        this.auditService = auditService;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TicketDTO createTicket(UUID reportedBy, TicketCreateRequest request) {
        log.info("Creating ticket by user {}: {}", reportedBy, request.subject());

        Ticket ticket = Ticket.builder()
                .reportedBy(reportedBy)
                .studentId(request.studentId() != null && !request.studentId().isBlank()
                        ? UUID.fromString(request.studentId().trim()) : null)
                .subject(request.subject())
                .description(request.description())
                .priority(resolvePriority(request.priority()).name())
                .category(resolveCategory(request.category()).name())
                .department(request.department())
                .campus(request.campus())
                .building(request.building())
                .room(request.room())
                .deviceType(request.deviceType())
                .build();

        Long seq = ticketRepository.nextTicketReferenceNumber();
        ticket.setReferenceNumber(String.format("TKT-%06d", seq));

        Ticket saved = ticketRepository.save(ticket);
        slaService.createSlaForTicket(saved.getId(), saved.getPriority());
        auditService.record(saved.getId(), "CREATED", null, saved.getStatus(), reportedBy, null);
        autoAssignToSupportStaff(saved);

        User reporter = userRepository.findById(reportedBy)
                .orElseThrow(() -> new EntityNotFoundException("User", reportedBy));

        eventPublisher.publishEvent(new NotificationEvent(
                reportedBy, "Ticket Created",
                "Your ticket \"" + saved.getSubject() + "\" has been submitted. Reference: " + saved.getReferenceNumber(),
                NotificationType.HELPDESK,
                "/student/support/tickets/" + saved.getId(),
                "TICKET", saved.getId()
        ));

        return toDTO(saved);
    }
    @Transactional
    public void forwardTicket(UUID ticketId, UUID forwardedByUserId,
                              String department, String note) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));

        if (forwardingRepository.existsByTicketIdAndForwardedToDepartmentAndStatus(
                ticketId, department, "PENDING")) {
            throw new IllegalStateException(
                    "Ticket is already forwarded to " + department + " and pending");
        }

        TicketForwarding forwarding = TicketForwarding.builder()
                .ticketId(ticketId)
                .forwardedToDepartment(department)
                .forwardedBy(forwardedByUserId)
                .reason(note)
                .build();
        forwardingRepository.save(forwarding);

        String commentText = "Ticket forwarded to " + department + " department"
                + (note != null && !note.isBlank() ? ": " + note : "");
        addComment(ticketId, forwardedByUserId, commentText, false);

        auditService.record(ticketId, "FORWARDED", ticket.getStatus(),
                ticket.getStatus(), forwardedByUserId,
                "Forwarded to " + department + ": " + (note != null ? note : ""));
    }
    private void autoAssignToSupportStaff(Ticket ticket) {
        List<User> supportStaff = userRepository.findAllHelpdeskStaff();
        if (supportStaff.isEmpty()) {
            log.info("No IT support staff users found. Ticket remains OPEN.");
            return;
        }

        UUID bestStaffId = null;
        long minLoad = Long.MAX_VALUE;

        for (User staff : supportStaff) {
            long activeCount = ticketRepository.countActiveByAssignedTo(staff.getId());
            if (activeCount < minLoad) {
                minLoad = activeCount;
                bestStaffId = staff.getId();
            }
        }

        if (bestStaffId == null) return;

        User systemUser = userRepository.findByUsername("system")
                .orElseGet(() -> {
                    User sys = new User();
                    sys.setId(UUID.randomUUID());
                    return sys;
                });

        ticket.assignTo(bestStaffId, systemUser.getId());
        Ticket saved = ticketRepository.save(ticket);
        auditService.record(saved.getId(), "AUTO_ASSIGNED", "OPEN", "ASSIGNED",
                bestStaffId, "Auto-assigned to " + bestStaffId);

        eventPublisher.publishEvent(new NotificationEvent(
                bestStaffId, "New Ticket Assigned",
                "Ticket \"" + ticket.getSubject() + "\" has been auto-assigned to you.",
                NotificationType.HELPDESK,
                "/helpdesk/tickets/" + ticket.getId(),
                "TICKET", ticket.getId()
        ));
    }
    @Transactional
    public void resolveForwarding(UUID forwardingId, UUID resolverId) {
        TicketForwarding fwd = forwardingRepository.findById(forwardingId)
                .orElseThrow(() -> new EntityNotFoundException("TicketForwarding", forwardingId));

        fwd.setStatus("RESOLVED");
        fwd.setResolvedAt( LocalDateTime.now());
        forwardingRepository.save(fwd);

        User resolver = userRepository.findById(resolverId).orElse(null);
        String resolverName = resolver != null ? resolver.getUsername() : "Department staff";
        addComment(fwd.getTicketId(), resolverId,
                resolverName + " from " + fwd.getForwardedToDepartment()
                        + " department has resolved the forwarded request.", false);
    }

    @Transactional
    public TicketDTO resolveTicket(UUID ticketId, UUID resolverId) {
        log.info("Resolving ticket {} by user {}", ticketId, resolverId);
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));
        ticket.resolve();
        Ticket saved = ticketRepository.save(ticket);
        slaService.markResolved(ticketId);
        auditService.record(ticketId, "RESOLVED", ticket.getStatus(), "CLOSED", resolverId, null);

        eventPublisher.publishEvent(new NotificationEvent(
                saved.getReportedBy(), "Ticket Resolved",
                "Your ticket \"" + saved.getSubject() + "\" has been resolved and closed.",
                NotificationType.HELPDESK,
                "/student/support/tickets/" + saved.getId(),
                "TICKET", saved.getId()
        ));
        return toDTO(saved);
    }

    @Transactional
    public TicketDTO startProgress(UUID ticketId, UUID userId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));
        ticket.startProgress();
        Ticket saved2 = ticketRepository.save(ticket);
        auditService.record(saved2.getId(), "STARTED_PROGRESS", "ASSIGNED", "IN_PROGRESS", userId, null);
        return toDTO(saved2);
    }

    @Transactional
    public TicketDTO waitForStudent(UUID ticketId, UUID userId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));
        ticket.waitForStudent();
        Ticket saved3 = ticketRepository.save(ticket);
        auditService.record(saved3.getId(), "WAITING", "IN_PROGRESS", "WAITING_FOR_STUDENT", userId, null);
        return toDTO(saved3);
    }

    @Transactional
    public TicketDTO assignTicket(UUID ticketId, UUID supportUserId, UUID assignedByUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));
        String oldStatus = ticket.getStatus();
        ticket.assignTo(supportUserId, assignedByUserId);
        Ticket saved = ticketRepository.save(ticket);
        auditService.record(ticketId, "MANUALLY_ASSIGNED", oldStatus, saved.getStatus(), assignedByUserId,
                "Assigned to user " + supportUserId);

        User assignedUser = userRepository.findById(supportUserId).orElse(null);
        eventPublisher.publishEvent(new NotificationEvent(
                supportUserId, "Ticket Assigned",
                "Ticket \"" + saved.getSubject() + "\" has been assigned to you.",
                NotificationType.HELPDESK,
                "/helpdesk/tickets/" + saved.getId(),
                "TICKET", saved.getId()
        ));
        return toDTO(saved);
    }

    @Transactional
    public TicketCommentDTO addComment(UUID ticketId, UUID authorId, String message, boolean isInternal) {
        log.info("Adding comment to ticket {} by user {}", ticketId, authorId);

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));

        if ("CLOSED".equals(ticket.getStatus())) {
            if (!isInternal) {
                ticket.reopen();
                ticketRepository.save(ticket);
                auditService.record(ticketId, "REOPENED", "CLOSED", "REOPENED", authorId, "Comment added to closed ticket");
            }
        }

        TicketComment comment = TicketComment.builder()
                .ticketId(ticketId)
                .authorId(authorId)
                .message(message)
                .isInternal(isInternal)
                .build();
        TicketComment saved = commentRepository.save(comment);

        User author = userRepository.findById(authorId).orElse(null);
        String authorName = author != null ? author.getUsername() : "Unknown";

        if (!isInternal) {
            if (ticket.getAssignedTo() != null && !ticket.getAssignedTo().equals(authorId)) {
                eventPublisher.publishEvent(new NotificationEvent(
                        ticket.getAssignedTo(), "New Reply on Ticket",
                        ticket.getSubject() + " - " + authorName + " replied.",
                        NotificationType.HELPDESK,
                        "/helpdesk/tickets/" + ticketId,
                        "TICKET", ticketId
                ));
            }
            if (!ticket.getReportedBy().equals(authorId)) {
                eventPublisher.publishEvent(new NotificationEvent(
                        ticket.getReportedBy(), "New Reply on Ticket",
                        ticket.getSubject() + " - " + authorName + " replied.",
                        NotificationType.HELPDESK,
                        "/student/support/tickets/" + ticketId,
                        "TICKET", ticketId
                ));
            }
        }

        return mapper.toCommentDTO(saved, authorName);
    }

    public TicketDTO getTicketById(UUID ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));
        return toDTO(ticket);
    }

    public List<TicketDTO> getTicketsByUser(UUID userId) {
        return ticketRepository.findByUser(userId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<TicketDTO> getTicketsByReporter(UUID userId) {
        return ticketRepository.findByReportedByOrderByCreatedAtDesc(userId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<TicketDTO> getTicketsByAssignedTo(UUID userId) {
        return ticketRepository.findByAssignedToOrderByCreatedAtDesc(userId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<TicketDTO> getAllTickets() {
        return ticketRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public void bulkResolve(List<UUID> ticketIds, UUID resolverId) {
        for (UUID id : ticketIds) {
            resolveTicket(id, resolverId);
        }
    }

    @Transactional
    public void bulkAssign(List<UUID> ticketIds, UUID supportUserId, UUID assignedByUserId) {
        for (UUID id : ticketIds) {
            assignTicket(id, supportUserId, assignedByUserId);
        }
    }

    public List<TicketCommentDTO> getCommentsByTicketId(UUID ticketId) {
        return commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .map(c -> {
                    User author = userRepository.findById(c.getAuthorId()).orElse(null);
                    String name = author != null ? author.getUsername() : "Unknown";
                    return mapper.toCommentDTO(c, name);
                })
                .collect(Collectors.toList());
    }

    public List<TicketAudit> getAuditTrail(UUID ticketId) {
        return auditRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public TicketPageResponse searchTickets(TicketSearchRequest req) {
        Specification<Ticket> spec = TicketSpecification.withFilters(
                req.search(), req.status(), req.priority(), req.category(),
                req.assignedTo(), req.reportedBy(), req.dateFrom(), req.dateTo());

        Sort sort = req.sortDir().equalsIgnoreCase("asc")
                ? Sort.by(req.sortBy()).ascending()
                : Sort.by(req.sortBy()).descending();
        Pageable pageable = PageRequest.of(req.page(), req.size(), sort);

        Page<Ticket> page = ticketRepository.findAll(spec, pageable);
        List<TicketDTO> dtos = page.getContent().stream().map(this::toDTO).collect(Collectors.toList());

        return new TicketPageResponse(dtos, req.page(), req.size(), page.getTotalElements(), page.getTotalPages());
    }

    private TicketDTO toDTO(Ticket ticket) {
        User reporter = userRepository.findById(ticket.getReportedBy()).orElse(null);
        User assigned = ticket.getAssignedTo() != null
                ? userRepository.findById(ticket.getAssignedTo()).orElse(null) : null;
        int commentCount = (int) commentRepository.countByTicketId(ticket.getId());
        int attachmentCount = (int) attachmentRepository.countByTicketIdAndIsRemovedFalse(ticket.getId());
        return mapper.toDTO(ticket,
                reporter != null ? reporter.getUsername() : "Unknown",
                assigned != null ? assigned.getUsername() : null,
                commentCount, attachmentCount);
    }

    private TicketPriority resolvePriority(String priority) {
        if (priority == null) return TicketPriority.MEDIUM;
        try { return TicketPriority.valueOf(priority.toUpperCase()); }
        catch (IllegalArgumentException e) { return TicketPriority.MEDIUM; }
    }

    private TicketCategory resolveCategory(String category) {
        if (category == null) return TicketCategory.GENERAL;
        try { return TicketCategory.valueOf(category.toUpperCase()); }
        catch (IllegalArgumentException e) { return TicketCategory.GENERAL; }
    }

    public String nextTicketReferenceNumber() {
        Long seq = ticketRepository.nextTicketReferenceNumber();
        return String.format("TKT-%06d", seq + 1);
    }

    public String getReferenceNumber() {
        return "";
    }

    public void assignTo(UUID ticketId, UUID userId) {
        assignTicket(ticketId, userId, userId);
    }

    public void resolve(UUID ticketId, UUID userId) {
        resolveTicket(ticketId, userId);
    }

    public void reopen(UUID ticketId, UUID userId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket", ticketId));
        ticket.reopen();
        ticketRepository.save(ticket);
        auditService.record(ticketId, "REOPENED", "CLOSED", "REOPENED", userId, null);
    }

    public TicketCommentDTO toCommentDTO(TicketComment comment, String authorName) {
        return mapper.toCommentDTO(comment, authorName);
    }
}
