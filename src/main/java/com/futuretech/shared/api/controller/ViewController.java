package com.futuretech.shared.api.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {

    @GetMapping("/index")
    public String home() {
        return "index";
    }

    @GetMapping("/signup")
    public String signup() {
        return "auth/signup";
    }

}
