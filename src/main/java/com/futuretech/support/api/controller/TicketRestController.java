package com.futuretech.support.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.shared.domain.exception.EntityNotFoundException;
import com.futuretech.support.api.dto.DashboardChartsDTO;
import com.futuretech.support.api.dto.TicketDTO;
import com.futuretech.support.api.dto.TicketPageResponse;
import com.futuretech.support.api.dto.TicketSearchRequest;
import com.futuretech.support.api.dto.BulkAssignRequest;
import com.futuretech.support.api.dto.StaffMemberDTO;
import com.futuretech.support.application.service.FeedbackService;
import com.futuretech.support.application.service.HelpdeskDashboardService;
import com.futuretech.support.application.service.TicketService;
import com.futuretech.support.domain.entity.TicketAudit;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/support/tickets")
public class TicketRestController {

    private final TicketService ticketService;
    private final HelpdeskDashboardService dashboardService;
    private final UserRepository userRepository;
    private final FeedbackService feedbackService;

    public static TicketRestController createTicketRestController(TicketService ticketService, HelpdeskDashboardService dashboardService,
                                                                  UserRepository userRepository, FeedbackService feedbackService) {
        return new TicketRestController ( ticketService, dashboardService, userRepository, feedbackService );
    }

    @GetMapping("/staff")
    public ResponseEntity<ApiResponse<List<StaffMemberDTO>>> listStaff() {
        List<User> helpdeskUsers = userRepository.findAll().stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName().equals("HELPDESK")))
                .collect(Collectors.toList());
        List<StaffMemberDTO> dtos = helpdeskUsers.stream().map(u -> {
            long count = dashboardService.getActiveTicketCountForUser(u.getId());
            return new StaffMemberDTO(u.getId(), u.getUsername(), u.getEmail(), count);
        }).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("OK", dtos));
    }

    private TicketRestController(TicketService ticketService, HelpdeskDashboardService dashboardService,
                                 UserRepository userRepository, FeedbackService feedbackService) {
        this.ticketService = ticketService;
        this.dashboardService = dashboardService;
        this.userRepository = userRepository;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/dashboard/charts")
    public ResponseEntity<ApiResponse<DashboardChartsDTO>> getDashboardCharts() {
        return ResponseEntity.ok(ApiResponse.success("OK", dashboardService.getChartsData()));
    }

    @GetMapping
    public ResponseEntity<List<TicketDTO>> getAllTickets() {
        return ResponseEntity.ok(ticketService.getAllTickets());
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<TicketPageResponse>> searchTickets(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) UUID assignedTo,
            @RequestParam(required = false) UUID reportedBy,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        LocalDateTime from = dateFrom != null ? LocalDateTime.parse(dateFrom) : null;
        LocalDateTime to = dateTo != null ? LocalDateTime.parse(dateTo) : null;
        TicketSearchRequest req = new TicketSearchRequest(search, status, priority, category,
                assignedTo, reportedBy, from, to, page, size, sortBy, sortDir);
        return ResponseEntity.ok(ApiResponse.success("OK", ticketService.searchTickets(req)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TicketDTO> getTicket(@PathVariable UUID id) {
        return ResponseEntity.ok(ticketService.getTicketById(id));
    }

    @PostMapping("/bulk/resolve")
    public ResponseEntity<ApiResponse<Void>> bulkResolve(@RequestBody List<UUID> ticketIds, Principal principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new EntityNotFoundException("User", principal.getName()));
        ticketService.bulkResolve(ticketIds, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Resolved", null));
    }

    @PostMapping("/bulk/assign")
    public ResponseEntity<ApiResponse<Void>> bulkAssign(@RequestBody BulkAssignRequest request, Principal principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new EntityNotFoundException("User", principal.getName()));
        ticketService.bulkAssign(request.ticketIds(), request.supportUserId(), user.getId());
        return ResponseEntity.ok(ApiResponse.success("Assigned", null));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<TicketDTO> resolveTicket(@PathVariable UUID id, Principal principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new EntityNotFoundException("User", principal.getName()));
        return ResponseEntity.ok(ticketService.resolveTicket(id, user.getId()));
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<ApiResponse<Void>> submitFeedback(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        int rating = Integer.parseInt(body.getOrDefault("rating", "0").toString());
        String comment = (String) body.getOrDefault("comment", null);
        feedbackService.submit(id, rating, comment);
        return ResponseEntity.ok(ApiResponse.success("Feedback submitted", null));
    }

    @GetMapping("/{id}/audit")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAuditTrail(@PathVariable UUID id) {
        List<TicketAudit> audits = ticketService.getAuditTrail(id);
        List<Map<String, Object>> result = audits.stream().map(a -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", a.getId().toString());
            m.put("action", a.getAction());
            m.put("previousStatus", a.getOldStatus());
            m.put("newStatus", a.getNewStatus());
            m.put("performedBy", a.getChangedBy() != null ? a.getChangedBy().toString() : null);
            m.put("performedByName", a.getChangedBy() != null
                    ? userRepository.findById(a.getChangedBy()).map(User::getUsername).orElse("Unknown")
                    : null);
            m.put("details", a.getComment());
            m.put("createdAt", a.getCreatedAt() != null ? a.getCreatedAt().toString() : null);
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("OK", result));
    }
}
