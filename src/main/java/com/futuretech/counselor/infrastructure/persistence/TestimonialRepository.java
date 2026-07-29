package com.futuretech.counselor.infrastructure.persistence;

import com.futuretech.counselor.domain.Testimonial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TestimonialRepository extends JpaRepository<Testimonial, UUID> {
    List<Testimonial> findByActiveTrueOrderBySortOrder();
    List<Testimonial> findAllByOrderBySortOrder();
    List<Testimonial> findByActiveFalseOrderBySubmittedAtDesc();
    List<Testimonial> findByFeaturedTrueAndActiveTrueOrderBySortOrder();
    List<Testimonial> findByStudentId(UUID studentId);
}
