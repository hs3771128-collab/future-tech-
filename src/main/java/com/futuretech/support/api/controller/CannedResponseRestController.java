package com.futuretech.support.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.shared.domain.exception.EntityNotFoundException;
import com.futuretech.support.application.service.CannedResponseService;
import com.futuretech.support.domain.entity.CannedResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/support/canned-responses")
@PreAuthorize("hasRole('HELPDESK')")
public class CannedResponseRestController {

    private final CannedResponseService service;
    private final UserRepository userRepository;

    public CannedResponseRestController(CannedResponseService service, UserRepository userRepository) {
        this.service = service;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CannedResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success("OK", service.getAll()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CannedResponse>> create(@RequestParam String title,
                                                               @RequestParam String body,
                                                               @RequestParam(required = false) String category,
                                                               Principal principal) {
        User user = userRepository.findByEmailIgnoreCase(principal.getName())
                .orElseThrow(() -> new EntityNotFoundException("User", principal.getName()));
        return ResponseEntity.ok(ApiResponse.success("Created", service.create(title, body, category, user.getId())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Deleted", null));
    }
}
