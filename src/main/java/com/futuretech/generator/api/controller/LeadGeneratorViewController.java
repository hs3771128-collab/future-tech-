package com.futuretech.generator.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.application.RegionService;
import com.futuretech.generator.domain.Lead;
import com.futuretech.generator.domain.LeadSource;
import com.futuretech.generator.domain.LeadStatus;
import com.futuretech.generator.domain.Region;
import com.futuretech.notification.application.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/generator")
public class LeadGeneratorViewController {

    private final LeadService leadService;
    private final UserRepository userRepository;
    private final RegionService regionService;
    private final NotificationService notificationService;

    public LeadGeneratorViewController(LeadService leadService, UserRepository userRepository,
                                       RegionService regionService, NotificationService notificationService) {
        this.leadService = leadService;
        this.userRepository = userRepository;
        this.regionService = regionService;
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
        List<Lead> myLeads = leadService.getLeadsByGenerator(user.getId());
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);
        long todayCount = leadService.getLeadCountByGeneratedBetween(user.getId(), todayStart, todayEnd);

        model.addAttribute("totalLeads", myLeads.size());
        model.addAttribute("todayLeads", todayCount);
        model.addAttribute("newLeads", myLeads.stream().filter(l -> l.getStatus() == LeadStatus.NEW).count());
        model.addAttribute("recentLeads", myLeads.stream().limit(5).toList());
        addCommon(model, auth, "dashboard");
        return "generator/dashboard";
    }

    @GetMapping("/leads/add")
    public String showAddLead(Model model, Authentication auth) {
        List<Region> regions = regionService.getAllRegions().stream()
                .filter(Region::isActive)
                .toList();
        model.addAttribute("regions", regions);
        addCommon(model, auth, "add-lead");
        return "generator/add-lead";
    }

    private String sanitize(String val) {
        return val == null ? null : val.strip();
    }

    private boolean matches(String val, String regex) {
        return val != null && !val.isBlank() && val.matches(regex);
    }

    private String validateLead(String studentName, String fatherName, String phone, String cnic,
                                String collegeName, String city, String interestedProgram, String sourceDetail) {
        if (studentName == null || studentName.isBlank())
            return "Student name is required.";
        if (!studentName.strip().matches("[A-Za-z\\s.\\-']+"))
            return "Student name must contain only letters and spaces.";
        if (fatherName != null && !fatherName.isBlank() && !fatherName.strip().matches("[A-Za-z\\s.\\-']+"))
            return "Father name must contain only letters and spaces.";
        if (phone == null || !phone.strip().matches("\\d{11}"))
            return "Phone must be exactly 11 digits (e.g., 03123456789).";
        if (cnic != null && !cnic.isBlank() && !cnic.strip().matches("(\\d{5}-\\d{7}-\\d{1})|\\d{13}"))
            return "CNIC format: 42201-1234567-8 or B-Form: 13 digits.";
        if (collegeName != null && !collegeName.isBlank() && !collegeName.strip().matches("[A-Za-z\\s.\\-]+"))
            return "College name must contain only letters and spaces.";
        if (city != null && !city.isBlank() && !city.strip().matches("[A-Za-z\\s]+"))
            return "City must contain only letters and spaces.";
        if (interestedProgram != null && !interestedProgram.isBlank() && !interestedProgram.strip().matches("[A-Za-z\\s.]+"))
            return "Interested program must contain only letters, dots, and spaces.";
        if (sourceDetail != null && !sourceDetail.isBlank() && !sourceDetail.strip().matches("[A-Za-z\\s,]+"))
            return "Source detail must contain only letters, commas, and spaces.";
        return null;
    }

    @PostMapping("/leads/add")
    public String addLead(@RequestParam String studentName, @RequestParam(required = false) String fatherName,
                          @RequestParam String phone, @RequestParam(required = false) String email,
                          @RequestParam(required = false) String cnic,
                          @RequestParam(required = false) String collegeName,
                          @RequestParam(required = false) String collegeClass,
                          @RequestParam(required = false) String city,
                          @RequestParam(required = false) String interestedProgram,
                          @RequestParam(required = false) String sourceDetail,
                          @RequestParam(required = false) String notes,
                          @RequestParam(required = false) UUID regionId,
                          Authentication auth, Model model) {
        String error = validateLead(studentName, fatherName, phone, cnic, collegeName, city, interestedProgram, sourceDetail);
        if (error != null) {
            model.addAttribute("errorMessage", error);
            return showAddLead(model, auth);
        }
        try {
            User user = getCurrentUser(auth);
            leadService.createLead(sanitize(studentName), sanitize(fatherName), sanitize(phone), sanitize(email),
                    sanitize(cnic), sanitize(collegeName), sanitize(collegeClass), sanitize(city),
                    sanitize(interestedProgram), LeadSource.FIELD_COLLECTION, sanitize(sourceDetail),
                    sanitize(notes), user.getId(), regionId);
            model.addAttribute("successMessage", "Lead added successfully!");
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Failed: " + e.getMessage());
        }
        return "redirect:/generator/leads";
    }

    @GetMapping("/leads")
    public String myLeads(Model model, Authentication auth) {
        User user = getCurrentUser(auth);
        model.addAttribute("leads", leadService.getLeadsByGenerator(user.getId()));
        addCommon(model, auth, "my-leads");
        return "generator/my-leads";
    }

    @GetMapping("/leads/{id}")
    public String leadDetails(@PathVariable UUID id, Model model, Authentication auth) {
        model.addAttribute("lead", leadService.getLead(id));
        addCommon(model, auth, "my-leads");
        return "generator/lead-details";
    }

    @GetMapping("/leads/{id}/edit")
    public String showEditLead(@PathVariable UUID id, Model model, Authentication auth) {
        List<Region> regions = regionService.getAllRegions().stream()
                .filter(Region::isActive)
                .toList();
        model.addAttribute("lead", leadService.getLead(id));
        model.addAttribute("regions", regions);
        addCommon(model, auth, "my-leads");
        return "generator/add-lead";
    }

    @PostMapping("/leads/{id}/edit")
    public String editLead(@PathVariable UUID id,
                           @RequestParam String studentName, @RequestParam(required = false) String fatherName,
                           @RequestParam String phone, @RequestParam(required = false) String email,
                           @RequestParam(required = false) String cnic,
                           @RequestParam(required = false) String collegeName,
                           @RequestParam(required = false) String collegeClass,
                           @RequestParam(required = false) String city,
                           @RequestParam(required = false) String interestedProgram,
                           @RequestParam(required = false) String sourceDetail,
                           @RequestParam(required = false) String notes,
                           Authentication auth, Model model) {
        String error = validateLead(studentName, fatherName, phone, cnic, collegeName, city, interestedProgram, sourceDetail);
        if (error != null) {
            model.addAttribute("errorMessage", error);
            return showEditLead(id, model, auth);
        }
        try {
            leadService.updateLead(id, sanitize(studentName), sanitize(fatherName), sanitize(phone), sanitize(email),
                    sanitize(cnic), sanitize(collegeName), sanitize(collegeClass), sanitize(city),
                    sanitize(interestedProgram), sanitize(notes), null, null);
            model.addAttribute("successMessage", "Lead updated successfully!");
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Failed: " + e.getMessage());
        }
        return "redirect:/generator/leads";
    }

    @PostMapping("/leads/{id}/delete")
    public String deleteLead(@PathVariable UUID id, Authentication auth, Model model) {
        try {
            leadService.deleteLead(id);
            model.addAttribute("successMessage", "Lead deleted successfully!");
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Failed: " + e.getMessage());
        }
        return "redirect:/generator/leads";
    }

    @GetMapping("/performance")
    public String performance(Model model, Authentication auth) {
        User user = getCurrentUser(auth);
        List<Lead> myLeads = leadService.getLeadsByGenerator(user.getId());
        model.addAttribute("totalLeads", myLeads.size());
        model.addAttribute("convertedLeads", myLeads.stream().filter(l -> l.getStatus() == LeadStatus.CONVERTED).count());
        model.addAttribute("lostLeads", myLeads.stream().filter(l -> l.getStatus() == LeadStatus.LOST).count());
        addCommon(model, auth, "performance");
        return "generator/performance";
    }

    @GetMapping("/notifications")
    public String notifications(Model model, Authentication auth) {
        addCommon(model, auth, "notifications");
        return "generator/notifications";
    }

    @GetMapping("/profile")
    public String profile(Model model, Authentication auth) {
        addCommon(model, auth, "profile");
        return "generator/profile";
    }
}
