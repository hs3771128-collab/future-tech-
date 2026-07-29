package com.futuretech.shared.infrastructure.persistence;

import com.futuretech.shared.domain.ratelimit.RateLimitBucket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RateLimitBucketRepository extends JpaRepository<RateLimitBucket, UUID> {
    Optional<RateLimitBucket> findByBucketKey(String bucketKey);
}
