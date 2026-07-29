package com.futuretech.counselor.api.controller;

import com.futuretech.auth.application.AuthService;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.counselor.application.TargetService;
import com.futuretech.counselor.application.TestimonialService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/admin/crm")
@PreAuthorize("hasAuthority('student:read')")
public class AdminCrmViewController {

    private final TargetService targetService;
    private final TestimonialService testimonialService;
    private final AuthService authService;

    public AdminCrmViewController(TargetService targetService, TestimonialService testimonialService,
                                  AuthService authService) {
        this.targetService = targetService;
        this.testimonialService = testimonialService;
        this.authService = authService;
    }

    @GetMapping("/targets")
    public String targets(Model model) {
        model.addAttribute("targets", targetService.getAllTargets());
        List<User> allUsers = authService.getAllUsers();
        List<User> crmUsers = allUsers.stream()
                .filter(u -> u.getRoles().stream().anyMatch(r ->
                        r.getName().equals(Role.LEAD_GENERATOR) || r.getName().equals(Role.ADMISSION_COUNSELOR)))
                .toList();
        model.addAttribute("crmUsers", crmUsers);
        model.addAttribute("activePage", "crm-targets");
        return "admin/crm-targets";
    }

    @GetMapping("/testimonials")
    public String testimonials(Model model) {
        model.addAttribute("testimonials", testimonialService.getAllTestimonials());
        model.addAttribute("activePage", "crm-testimonials");
        return "admin/crm-testimonials";
    }
}
