package com.futuretech.support.application.service;

import com.futuretech.support.domain.entity.TicketFeedback;
import com.futuretech.support.infrastructure.persistence.TicketFeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class FeedbackService {

    private final TicketFeedbackRepository repository;

    public FeedbackService(TicketFeedbackRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TicketFeedback submit(UUID ticketId, int rating, String comment) {
        TicketFeedback feedback = TicketFeedback.builder()
                .ticketId(ticketId).rating(rating).comment(comment).build();
        return repository.save(feedback);
    }

    public Optional<TicketFeedback> getByTicketId(UUID ticketId) {
        return repository.findByTicketId(ticketId);
    }

    public double getAverageRating() {
        Double avg = repository.getAverageRating();
        return avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
    }

    public long getTotalFeedbacks() {
        return repository.count();
    }
}
