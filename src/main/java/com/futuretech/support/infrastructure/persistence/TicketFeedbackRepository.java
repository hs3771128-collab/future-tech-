package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.TicketFeedback;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketFeedbackRepository extends JpaRepository<TicketFeedback, UUID> {
    Optional<TicketFeedback> findByTicketId(UUID ticketId);

    @Query("SELECT AVG(f.rating) FROM TicketFeedback f")
    Double getAverageRating();

    long count();
}
