package com.futuretech.shared.api.controller;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.application.FeatureService;
import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.UniversityFeature;
import com.futuretech.counselor.application.TestimonialService;
import com.futuretech.counselor.domain.Testimonial;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class ViewController {

    private final FeatureService featureService;
    private final AcademicsService academicsService;
    private final TestimonialService testimonialService;

    public ViewController(FeatureService featureService,
                          AcademicsService academicsService,
                          TestimonialService testimonialService) {
        this.featureService = featureService;
        this.academicsService = academicsService;
        this.testimonialService = testimonialService;
    }

    @GetMapping({"/", "/index"})
    public String home(Model model) {
        List<UniversityFeature> features = featureService.getActiveFeatures();
        List<AcademicProgram> programs = academicsService.getActivePrograms();
        List<Testimonial> testimonials = testimonialService.getActiveTestimonials();

        model.addAttribute("features", features);
        model.addAttribute("programs", programs);
        model.addAttribute("testimonials", testimonials);
        return "index";
    }

    @GetMapping("/signup")
    public String signup() {
        return "auth/signup";
    }

}
