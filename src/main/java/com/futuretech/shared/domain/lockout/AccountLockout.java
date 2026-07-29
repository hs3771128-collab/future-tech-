package com.futuretech.shared.domain.lockout;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "account_lockouts", indexes = {
    @Index(name = "idx_lockout_user", columnList = "user_id"),
    @Index(name = "idx_lockout_locked_until", columnList = "locked_until")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountLockout {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "permanently_locked", nullable = false)
    private boolean permanentlyLocked;

    @Enumerated(EnumType.STRING)
    @Column(name = "lock_reason", nullable = false, length = 50)
    private LockoutReason lockReason;

    @Column(name = "locked_by", length = 36)
    private String lockedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public boolean isLocked() {
        if (permanentlyLocked) return true;
        if (lockedUntil == null) return false;
        return LocalDateTime.now().isBefore(lockedUntil);
    }
}
