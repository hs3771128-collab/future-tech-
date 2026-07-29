package com.futuretech.academics.infrastructure.persistence;

import com.futuretech.academics.domain.UniversityFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UniversityFeatureRepository extends JpaRepository<UniversityFeature, UUID> {
    List<UniversityFeature> findByActiveTrueOrderBySortOrder();
    List<UniversityFeature> findAllByOrderBySortOrder();
}
