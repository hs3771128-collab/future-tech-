package com.futuretech.support.api.controller;

import com.futuretech.shared.api.ApiResponse;
import com.futuretech.support.api.dto.FeedbackSubmitRequest;
import com.futuretech.support.application.service.FeedbackService;
import com.futuretech.support.domain.entity.TicketFeedback;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/support/feedback")
public class FeedbackRestController {

    private final FeedbackService feedbackService;

    public FeedbackRestController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TicketFeedback>> submit(@RequestBody FeedbackSubmitRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Feedback submitted",
                feedbackService.submit(request.ticketId(), request.rating(), request.comment())));
    }

    @GetMapping("/{ticketId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TicketFeedback>> getByTicket(@PathVariable UUID ticketId) {
        return ResponseEntity.ok(ApiResponse.success("OK",
                feedbackService.getByTicketId(ticketId).orElse(null)));
    }
}
