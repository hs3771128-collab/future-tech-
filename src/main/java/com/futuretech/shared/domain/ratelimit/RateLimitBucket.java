package com.futuretech.shared.domain.ratelimit;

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
@Table(name = "rate_limit_buckets", indexes = {
    @Index(name = "idx_rl_bucket_key", columnList = "bucket_key", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitBucket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "bucket_key", nullable = false, length = 255, unique = true)
    private String bucketKey;

    @Column(name = "remaining_tokens", nullable = false)
    private int remainingTokens;

    @Column(name = "refill_at", nullable = false)
    private LocalDateTime refillAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
