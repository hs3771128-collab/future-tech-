package com.futuretech.counselor.application;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.counselor.domain.Target;
import com.futuretech.counselor.infrastructure.persistence.TargetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TargetService {

    private final TargetRepository targetRepository;
    private final UserRepository userRepository;

    public TargetService(TargetRepository targetRepository, UserRepository userRepository) {
        this.targetRepository = targetRepository;
        this.userRepository = userRepository;
    }

    public List<Target> getAllTargets() {
        return targetRepository.findAll();
    }

    public Target getTarget(UUID id) {
        return targetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Target not found: " + id));
    }

    public Target createOrUpdateTarget(UUID userId, Target.TargetType targetType, String month,
                                       int targetCount, UUID createdById) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        User createdBy = userRepository.findById(createdById)
                .orElseThrow(() -> new IllegalArgumentException("Creator not found: " + createdById));
        String year = month.length() >= 4 ? month.substring(0, 4) : month;
        Target target = targetRepository.findByUserIdAndTargetTypeAndMonth(userId, targetType, month)
                .orElse(Target.builder().user(user).targetType(targetType).month(month).year(year).createdBy(createdBy).build());
        target.setYear(year);
        target.setTargetCount(targetCount);
        return targetRepository.save(target);
    }

    public List<Target> getTargetsForUser(UUID userId, String month) {
        return targetRepository.findByUserIdAndMonth(userId, month);
    }

    public List<Target> getTargetsForMonth(String month) {
        return targetRepository.findByMonth(month);
    }

    public void deleteTarget(UUID id) {
        targetRepository.deleteById(id);
    }
}
