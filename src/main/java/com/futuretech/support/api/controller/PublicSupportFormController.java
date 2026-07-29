package com.futuretech.support.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.support.api.dto.TicketCreateRequest;
import com.futuretech.support.application.service.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/support/public")
public class PublicSupportFormController {

    private static final Logger log = LoggerFactory.getLogger(PublicSupportFormController.class);

    private final TicketService ticketService;
    private final UserRepository userRepository;

    public PublicSupportFormController(TicketService ticketService, UserRepository userRepository) {
        this.ticketService = ticketService;
        this.userRepository = userRepository;
    }

    @GetMapping("/new")
    public String newTicketForm(Model model) {
        model.addAttribute("pageTitle", "Submit a Support Ticket");
        return "support/public-ticket";
    }

    @PostMapping("/new")
    public String createTicket(@RequestParam String name,
                                @RequestParam String email,
                                @RequestParam String subject,
                                @RequestParam String description,
                                @RequestParam(required = false) String category,
                                RedirectAttributes ra) {
        if (name.isBlank() || email.isBlank() || subject.isBlank() || description.isBlank()) {
            ra.addFlashAttribute("error", "Please fill in all required fields.");
            return "redirect:/support/public/new";
        }

        UUID reporterId = resolveReporterId();
        if (reporterId == null) {
            log.error("No reporter found in the system for public ticket submission");
            ra.addFlashAttribute("error", "System is not ready to accept tickets yet. Please try again later.");
            return "redirect:/support/public/new";
        }

        String enhancedDesc = "--- Contact Information ---\nName: %s\nEmail: %s\n\n--- Issue Description ---\n%s"
                .formatted(name, email, description);

        TicketCreateRequest ticketReq = new TicketCreateRequest(
                null,
                subject,
                enhancedDesc,
                "MEDIUM",
                category != null && !category.isBlank() ? category : "GENERAL",
                null, null, null, null, null
        );

        try {
            ticketService.createTicket(reporterId, ticketReq);
            log.info("Public ticket created by {} ({})", name, email);
            ra.addFlashAttribute("success",
                    "Your ticket has been submitted. Our support team will reach out to you at <strong>"
                    + email + "</strong>.");
        } catch (Exception e) {
            log.error("Failed to create public ticket for {} ({}): {}", name, email, e.getMessage());
            ra.addFlashAttribute("error", "Something went wrong. Please try again later.");
        }

        return "redirect:/support/public/new";
    }

    private UUID resolveReporterId() {
        return userRepository.findByUsername("system")
                .map(User::getId)
                .orElseGet(() -> userRepository.findAll().stream()
                        .findFirst()
                        .map(User::getId)
                        .orElse(null));
    }
}
