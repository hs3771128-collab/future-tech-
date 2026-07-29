package com.futuretech.counselor.infrastructure.persistence;

import com.futuretech.counselor.domain.FollowUp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface FollowUpRepository extends JpaRepository<FollowUp, UUID> {
    List<FollowUp> findByLeadIdOrderByCreatedAtDesc(UUID leadId);
    List<FollowUp> findByCounselorIdOrderByCreatedAtDesc(UUID counselorId);
    List<FollowUp> findByNextFollowUpDateAndCounselorIdOrderByCreatedAtAsc(LocalDate date, UUID counselorId);
    List<FollowUp> findByNextFollowUpDateBeforeAndNextFollowUpDateIsNotNull(LocalDate date);
}
