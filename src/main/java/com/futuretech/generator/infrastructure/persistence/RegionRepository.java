package com.futuretech.generator.infrastructure.persistence;

import com.futuretech.generator.domain.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RegionRepository extends JpaRepository<Region, UUID> {
    List<Region> findByAssignedToId(UUID userId);
    List<Region> findAllByOrderByRegionNameAsc();
}
