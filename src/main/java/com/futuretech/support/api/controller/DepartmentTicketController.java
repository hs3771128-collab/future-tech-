package com.futuretech.support.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.finance.application.FinanceService;
import com.futuretech.shared.domain.exception.EntityNotFoundException;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import com.futuretech.support.api.dto.TicketCommentDTO;
import com.futuretech.support.api.dto.TicketDTO;
import com.futuretech.support.domain.entity.TicketForwarding;
import com.futuretech.support.infrastructure.persistence.TicketForwardingRepository;
import com.futuretech.support.application.service.TicketService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/department/tickets")
public class DepartmentTicketController {

    private final TicketService ticketService;
    private final TicketForwardingRepository forwardingRepository;
    private final UserRepository userRepository;
    private final FinanceService financeService;
    private final StudentService studentService;

    public DepartmentTicketController(TicketService ticketService,
                                      TicketForwardingRepository forwardingRepository,
                                      UserRepository userRepository,
                                      FinanceService financeService,
                                      StudentService studentService) {
        this.ticketService = ticketService;
        this.forwardingRepository = forwardingRepository;
        this.userRepository = userRepository;
        this.financeService = financeService;
        this.studentService = studentService;
    }

    private User getCurrentUser(Principal principal) {
        return userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new EntityNotFoundException("User", principal.getName()));
    }

    private String resolveDepartment(Principal principal) {
        User user = getCurrentUser(principal);
        // Determine which department this user belongs to
        return user.getRoles().stream()
                .map(r -> r.getName())
                .filter(name -> List.of("FINANCE", "ACADEMIC", "HELPDESK").contains(name))
                .findFirst()
                .orElse("GENERAL");
    }

    @GetMapping
    public String listDepartmentTickets(Model model, Principal principal) {
        User user = getCurrentUser(principal);
        String department = resolveDepartment(principal);

        List<TicketForwarding> forwards;
        if (department.equals("HELPDESK")) {
            // HELPDESK sees ALL pending forwards (monitoring view)
            forwards = forwardingRepository
                    .findByForwardedToDepartmentAndStatusOrderByCreatedAtDesc("FINANCE", "PENDING");
        } else {
            // Department sees only tickets forwarded to them
            forwards = forwardingRepository
                    .findByForwardedToDepartmentAndStatusOrderByCreatedAtDesc(department, "PENDING");
        }

        List<TicketDTO> tickets = forwards.stream()
                .map(f -> {
                    try { return ticketService.getTicketById(f.getTicketId()); }
                    catch (Exception e) { return null; }
                })
                .filter(t -> t != null)
                .collect(Collectors.toList());

        model.addAttribute("tickets", tickets);
        model.addAttribute("forwards", forwards);
        model.addAttribute("department", department);
        model.addAttribute("pageTitle", department + " - Forwarded Tickets");
        return "department/tickets";
    }

    @GetMapping("/{id}")
    public String viewDepartmentTicket(@PathVariable UUID id,
                                       Model model, Principal principal) {
        User user = getCurrentUser(principal);
        TicketDTO ticket = ticketService.getTicketById(id);
        List<TicketCommentDTO> comments = ticketService.getCommentsByTicketId(id);

        // Find the active forwarding record for this department
        String department = resolveDepartment(principal);
        List<TicketForwarding> forwards = forwardingRepository
                .findByTicketIdOrderByCreatedAtDesc(id);
        TicketForwarding activeForward = forwards.stream()
                .filter(f -> f.getStatus().equals("PENDING")
                        && f.getForwardedToDepartment().equals(department))
                .findFirst().orElse(null);

        // Fetch student fee data if department is FINANCE
        boolean showFeeStatus = department.equals("FINANCE");
        Object feeInvoices = null;
        if (showFeeStatus) {
            try {
                // resolve Student.id from ticket
                UUID studentUserId = ticket.reportedBy();
                Optional<Student> studentOpt = studentService.getStudentByUserId(studentUserId);
                if (studentOpt.isPresent()) {
                    feeInvoices = financeService.getInvoiceDTOsByStudent(studentOpt.get().getId());
                }
            } catch (Exception e) {
                // fee data unavailable — just skip
            }
        }

        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", comments);
        model.addAttribute("activeForward", activeForward);
        model.addAttribute("forwards", forwards);
        model.addAttribute("department", department);
        model.addAttribute("showFeeStatus", showFeeStatus);
        model.addAttribute("feeInvoices", feeInvoices);
        model.addAttribute("canReply", true);
        model.addAttribute("pageTitle", department + " - Ticket: " + ticket.subject());
        return "department/ticket-detail";
    }

    @PostMapping("/{id}/comment")
    public String addDepartmentComment(@PathVariable UUID id,
                                       @RequestParam String message,
                                       Principal principal,
                                       RedirectAttributes ra) {
        User user = getCurrentUser(principal);
        ticketService.addComment(id, user.getId(), message, false);
        ra.addFlashAttribute("success", "Comment added.");
        return "redirect:/department/tickets/" + id;
    }

    @PostMapping("/{id}/resolve-forward")
    public String resolveForward(@PathVariable UUID id,
                                 Principal principal,
                                 RedirectAttributes ra) {
        User user = getCurrentUser(principal);
        String department = resolveDepartment(principal);
        List<TicketForwarding> forwards = forwardingRepository.findByTicketIdOrderByCreatedAtDesc(id);
        TicketForwarding active = forwards.stream()
                .filter(f -> f.getStatus().equals("PENDING")
                        && f.getForwardedToDepartment().equals(department))
                .findFirst().orElseThrow(() ->
                        new EntityNotFoundException("TicketForwarding", id));
        ticketService.resolveForwarding(active.getId(), user.getId());
        ra.addFlashAttribute("success", "Forwarding resolved. Ticket returned to helpdesk.");
        return "redirect:/department/tickets/" + id;
    }
}