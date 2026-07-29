package com.futuretech.support.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.exception.EntityNotFoundException;
import com.futuretech.support.api.dto.TicketCommentDTO;
import com.futuretech.support.api.dto.TicketCreateRequest;
import com.futuretech.support.api.dto.TicketDTO;
import com.futuretech.support.application.service.TicketService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/student/support")
public class TicketViewController {

    private final TicketService ticketService;
    private final UserRepository userRepository;

    public TicketViewController(TicketService ticketService, UserRepository userRepository) {
        this.ticketService = ticketService;
        this.userRepository = userRepository;
    }

    private Optional<User> resolveCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName());
    }

    @GetMapping("/tickets")
    @PreAuthorize("hasRole('STUDENT')")
    public String listTickets(Model model, Authentication authentication) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }
        List<TicketDTO> tickets = ticketService.getTicketsByReporter(userOpt.get().getId());
        model.addAttribute("tickets", tickets);
        return "student/support/tickets";
    }

    @GetMapping("/tickets/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public String viewTicket(@PathVariable UUID id, Model model, Authentication authentication) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }
        TicketDTO ticket = ticketService.getTicketById(id);
        List<TicketCommentDTO> comments = ticketService.getCommentsByTicketId(id);
        boolean canReply = !"CLOSED".equals(ticket.status()) && !"RESOLVED".equals(ticket.status());
        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", comments);
        model.addAttribute("canReply", canReply);
        return "student/support/ticket-detail";
    }

    @GetMapping("/create-ticket")
    @PreAuthorize("hasRole('STUDENT')")
    public String showCreateForm(Model model) {
        model.addAttribute("request", new TicketCreateRequest(null, null, null, null, null, null, null, null, null, null));
        return "student/support/create-ticket";
    }

    @PostMapping("/create-ticket")
    @PreAuthorize("hasRole('STUDENT')")
    public String createTicket(@ModelAttribute TicketCreateRequest request,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }
        try {
            TicketDTO saved = ticketService.createTicket(userOpt.get().getId(), request);
            redirectAttributes.addFlashAttribute("success", "Ticket created successfully! Reference: " + saved.referenceNumber());
            return "redirect:/student/support/tickets/" + saved.id();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to create ticket: " + e.getMessage());
            return "redirect:/student/support/create-ticket";
        }
    }

    @PostMapping("/tickets/{id}/reply")
    @PreAuthorize("hasRole('STUDENT')")
    public String addReply(@PathVariable UUID id, @RequestParam String message,
                           Authentication authentication, RedirectAttributes redirectAttributes) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }
        ticketService.addComment(id, userOpt.get().getId(), message, false);
        redirectAttributes.addFlashAttribute("success", "Reply added successfully");
        return "redirect:/student/support/tickets/" + id;
    }
}
