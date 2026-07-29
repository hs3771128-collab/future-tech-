package com.futuretech.support.api.controller;

import com.futuretech.support.api.dto.TicketCommentDTO;
import com.futuretech.support.application.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/support/tickets/{ticketId}/comments")
public class TicketCommentRestController {

    private final TicketService ticketService;

    public TicketCommentRestController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public ResponseEntity<List<TicketCommentDTO>> getComments(@PathVariable UUID ticketId) {
        return ResponseEntity.ok(ticketService.getCommentsByTicketId(ticketId));
    }
}
