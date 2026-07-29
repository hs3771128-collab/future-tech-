package com.futuretech.generator.api.controller;

import com.futuretech.auth.application.AuthService;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.application.RegionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/admin/leadmgmt")
@PreAuthorize("hasAuthority('student:read')")
public class AdminLeadMgmtViewController {

    private final LeadService leadService;
    private final RegionService regionService;
    private final AuthService authService;

    public AdminLeadMgmtViewController(LeadService leadService, RegionService regionService,
                                       AuthService authService) {
        this.leadService = leadService;
        this.regionService = regionService;
        this.authService = authService;
    }

    @GetMapping("/leads")
    public String leads(Model model) {
        model.addAttribute("leads", leadService.getAllLeads());
        List<User> allUsers = authService.getAllUsers();
        List<User> counselors = allUsers.stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName().equals(Role.ADMISSION_COUNSELOR)))
                .toList();
        model.addAttribute("counselors", counselors);
        model.addAttribute("activePage", "leadmgmt-leads");
        return "admin/leadmgmt-leads";
    }

    @GetMapping("/regions")
    public String regions(Model model) {
        model.addAttribute("regions", regionService.getAllRegions());
        List<User> allUsers = authService.getAllUsers();
        List<User> leadUsers = allUsers.stream()
                .filter(u -> u.getRoles().stream().anyMatch(r ->
                        r.getName().equals(Role.LEAD_GENERATOR) || r.getName().equals(Role.ADMISSION_COUNSELOR)))
                .toList();
        model.addAttribute("leadUsers", leadUsers);
        model.addAttribute("allUsers", allUsers);
        model.addAttribute("activePage", "leadmgmt-regions");
        return "admin/leadmgmt-regions";
    }
}
