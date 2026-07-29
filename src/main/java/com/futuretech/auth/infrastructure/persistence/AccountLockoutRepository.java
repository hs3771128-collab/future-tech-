package com.futuretech.auth.infrastructure.persistence;

import com.futuretech.shared.domain.lockout.AccountLockout;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountLockoutRepository extends JpaRepository<AccountLockout, UUID> {
    Optional<AccountLockout> findByUserId(String userId);
}
