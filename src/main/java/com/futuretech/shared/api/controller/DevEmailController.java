package com.futuretech.shared.api.controller;

import com.futuretech.shared.infrastructure.email.DevEmailCapture;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dev")
@Profile("dev")
public class DevEmailController {

    private final DevEmailCapture capture;

    public DevEmailController(DevEmailCapture capture) {
        this.capture = capture;
    }

    @GetMapping("/emails")
    public String viewEmails(Model model) {
        model.addAttribute("emails", capture.getAll());
        return "dev/emails";
    }

    @PostMapping("/emails/clear")
    public String clearEmails() {
        capture.clear();
        return "redirect:/dev/emails";
    }
}
