package com.futuretech.support.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.exception.EntityNotFoundException;
import com.futuretech.support.api.dto.TicketDTO;
import com.futuretech.support.application.service.HelpdeskDashboardService;
import com.futuretech.support.application.service.TicketService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequestMapping("/helpdesk")
public class HelpdeskViewController {

    private final HelpdeskDashboardService dashboardService;
    private final TicketService ticketService;
    private final UserRepository userRepository;

    public HelpdeskViewController(HelpdeskDashboardService dashboardService,
                                   TicketService ticketService,
                                   UserRepository userRepository) {
        this.dashboardService = dashboardService;
        this.ticketService = ticketService;
        this.userRepository = userRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        var charts = dashboardService.getChartsData();
        Map<String, Long> counts = charts.ticketsByStatus();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("openCount", counts.getOrDefault("OPEN", 0L));
        data.put("assignedCount", counts.getOrDefault("ASSIGNED", 0L));
        data.put("inProgressCount", counts.getOrDefault("IN_PROGRESS", 0L));
        data.put("waitingCount", counts.getOrDefault("WAITING_FOR_STUDENT", 0L));
        data.put("totalActive",
                counts.getOrDefault("OPEN", 0L)
                + counts.getOrDefault("ASSIGNED", 0L)
                + counts.getOrDefault("IN_PROGRESS", 0L)
                + counts.getOrDefault("WAITING_FOR_STUDENT", 0L));
        data.put("totalResolved",
                counts.getOrDefault("RESOLVED", 0L)
                + counts.getOrDefault("CLOSED", 0L));

        model.addAttribute("data", data);
        model.addAttribute("pageTitle", "Help Desk Dashboard");
        return "helpdesk/dashboard";
    }

    @GetMapping("/tickets")
    public String listTickets(Model model) {
        List<TicketDTO> tickets = ticketService.getAllTickets();
        model.addAttribute("tickets", tickets);
        model.addAttribute("pageTitle", "All Tickets");
        return "helpdesk/tickets";
    }

    @GetMapping("/tickets/{id}")
    public String viewTicket(@PathVariable UUID id, Model model, Principal principal) {
        TicketDTO ticket = ticketService.getTicketById(id);
        var comments = ticketService.getCommentsByTicketId(id);
        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", comments);
        model.addAttribute("canReply", true);
        model.addAttribute("pageTitle", "Ticket: " + ticket.subject());
        return "helpdesk/ticket-detail";
    }

    @GetMapping("/notifications")
    public String notifications(Model model) {
        model.addAttribute("pageTitle", "Notifications");
        return "helpdesk/notifications";
    }

    @GetMapping("/profile")
    public String profile(Model model, Principal principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new EntityNotFoundException("User", principal.getName()));
        model.addAttribute("user", user);
        model.addAttribute("pageTitle", "My Profile");
        return "helpdesk/profile";
    }
}
