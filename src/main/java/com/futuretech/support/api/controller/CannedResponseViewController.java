package com.futuretech.support.api.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("helpdeskCannedResponseViewController")
@RequestMapping("/helpdesk")
public class CannedResponseViewController {

    @GetMapping("/canned-responses")
    public String listCannedResponses() {
        return "helpdesk/canned-responses";
    }
}
