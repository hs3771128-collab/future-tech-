package com.futuretech.counselor.infrastructure.persistence;

import com.futuretech.counselor.domain.Target;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TargetRepository extends JpaRepository<Target, UUID> {
    List<Target> findByUserId(UUID userId);
    List<Target> findByUserIdAndMonth(UUID userId, String month);
    Optional<Target> findByUserIdAndTargetTypeAndMonth(UUID userId, Target.TargetType targetType, String month);
    List<Target> findByMonth(String month);
}
