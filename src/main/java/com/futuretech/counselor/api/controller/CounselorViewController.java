package com.futuretech.counselor.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.counselor.application.FollowUpService;
import com.futuretech.counselor.application.TargetService;
import com.futuretech.counselor.domain.Conversion;
import com.futuretech.counselor.domain.FollowUp;
import com.futuretech.counselor.domain.FollowUpType;
import com.futuretech.counselor.domain.Target;
import com.futuretech.counselor.infrastructure.persistence.ConversionRepository;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.domain.Lead;
import com.futuretech.generator.domain.LeadStatus;
import com.futuretech.notification.application.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/counselor")
public class CounselorViewController {

    private final LeadService leadService;
    private final FollowUpService followUpService;
    private final TargetService targetService;
    private final ConversionRepository conversionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public CounselorViewController(LeadService leadService, FollowUpService followUpService,
                                   TargetService targetService, ConversionRepository conversionRepository,
                                   UserRepository userRepository, NotificationService notificationService) {
        this.leadService = leadService;
        this.followUpService = followUpService;
        this.targetService = targetService;
        this.conversionRepository = conversionRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByEmailIgnoreCase(auth.getName()).orElseThrow();
    }

    private void addCommon(Model model, Authentication auth, String activePage) {
        User user = getCurrentUser(auth);
        model.addAttribute("user", user);
        model.addAttribute("activePage", activePage);
        model.addAttribute("unreadNotifications", notificationService.getUnreadCount(user.getId()));
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, Authentication auth) {
        User user = getCurrentUser(auth);
        List<Lead> assignedLeads = leadService.getLeadsByCounselor(user.getId());
        long converted = leadService.getConversionCount(user.getId());
        long totalLeads = leadService.getLeadCount();
        List<FollowUp> todayFollowUps = followUpService.getTodayFollowUps(user.getId());
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        List<Target> targets = targetService.getTargetsForUser(user.getId(), month);

        model.addAttribute("assignedLeads", assignedLeads.size());
        model.addAttribute("convertedLeads", converted);
        model.addAttribute("totalLeads", totalLeads);
        model.addAttribute("pendingFollowUps", todayFollowUps.size());
        model.addAttribute("targets", targets);
        model.addAttribute("recentLeads", assignedLeads.stream().limit(5).toList());
        addCommon(model, auth, "dashboard");
        return "counselor/dashboard";
    }

    @GetMapping("/leads")
    public String allLeads(Model model, Authentication auth) {
        model.addAttribute("leads", leadService.getAllLeads());
        addCommon(model, auth, "all-leads");
        return "counselor/all-leads";
    }

    @GetMapping("/leads/my")
    public String myLeads(Model model, Authentication auth) {
        User user = getCurrentUser(auth);
        model.addAttribute("leads", leadService.getLeadsByCounselor(user.getId()));
        addCommon(model, auth, "my-leads");
        return "counselor/my-leads";
    }

    @GetMapping("/leads/{id}")
    public String leadDetails(@PathVariable UUID id, Model model, Authentication auth) {
        Lead lead = leadService.getLead(id);
        List<FollowUp> followUps = followUpService.getFollowUpsByLead(id);
        model.addAttribute("lead", lead);
        model.addAttribute("followUps", followUps);
        model.addAttribute("followUpTypes", FollowUpType.values());
        model.addAttribute("statuses", LeadStatus.values());
        addCommon(model, auth, "my-leads");
        return "counselor/lead-details";
    }

    @PostMapping("/leads/{id}/status")
    public String updateStatus(@PathVariable UUID id, @RequestParam String status, Authentication auth) {
        leadService.updateLeadStatus(id, LeadStatus.valueOf(status.toUpperCase()));
        return "redirect:/counselor/leads/" + id;
    }

    @PostMapping("/leads/{id}/follow-up")
    public String addFollowUp(@PathVariable UUID id, @RequestParam String followUpType,
                              @RequestParam String notes, @RequestParam(required = false) String outcome,
                              @RequestParam(required = false) LocalDate nextFollowUpDate,
                              Authentication auth) {
        User user = getCurrentUser(auth);
        followUpService.addFollowUp(id, user.getId(), FollowUpType.valueOf(followUpType.toUpperCase()),
                notes, outcome, nextFollowUpDate);
        leadService.updateLeadStatus(id, nextFollowUpDate != null ? LeadStatus.FOLLOW_UP_SCHEDULED : LeadStatus.CONTACTED);
        return "redirect:/counselor/leads/" + id;
    }

    @PostMapping("/leads/{id}/convert")
    public String convertLead(@PathVariable UUID id, @RequestParam LocalDate admissionDate,
                              @RequestParam String programEnrolled,
                              @RequestParam(required = false) String feeStatus,
                              @RequestParam(required = false) BigDecimal admissionFee,
                              @RequestParam(required = false) String remarks,
                              Authentication auth) {
        User user = getCurrentUser(auth);
        Lead lead = leadService.getLead(id);
        Conversion conversion = Conversion.builder()
                .lead(lead).counselor(user)
                .admissionDate(admissionDate).programEnrolled(programEnrolled)
                .feeStatus(feeStatus != null ? Conversion.FeeStatus.valueOf(feeStatus.toUpperCase()) : Conversion.FeeStatus.PENDING)
                .admissionFee(admissionFee).remarks(remarks)
                .build();
        conversionRepository.save(conversion);
        leadService.updateLeadStatus(id, LeadStatus.CONVERTED);
        return "redirect:/counselor/leads/" + id;
    }

    @PostMapping("/leads/{id}/lost")
    public String markLost(@PathVariable UUID id, @RequestParam String reason, Authentication auth) {
        leadService.updateLeadStatus(id, LeadStatus.LOST);
        return "redirect:/counselor/leads/" + id;
    }

    @GetMapping("/follow-up-queue")
    public String followUpQueue(Model model, Authentication auth) {
        User user = getCurrentUser(auth);
        model.addAttribute("todayFollowUps", followUpService.getTodayFollowUps(user.getId()));
        model.addAttribute("overdueFollowUps", followUpService.getOverdueFollowUps());
        addCommon(model, auth, "follow-up-queue");
        return "counselor/follow-up-queue";
    }

    @GetMapping("/targets")
    public String targets(Model model, Authentication auth) {
        User user = getCurrentUser(auth);
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        model.addAttribute("targets", targetService.getTargetsForUser(user.getId(), month));
        addCommon(model, auth, "targets");
        return "counselor/targets";
    }

    @GetMapping("/notifications")
    public String notifications(Model model, Authentication auth) {
        addCommon(model, auth, "notifications");
        return "counselor/notifications";
    }

    @GetMapping("/profile")
    public String profile(Model model, Authentication auth) {
        addCommon(model, auth, "profile");
        return "counselor/profile";
    }
}
