package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.SemesterGpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SemesterGpaRepository extends JpaRepository<SemesterGpa, UUID> {
    List<SemesterGpa> findByStudentIdOrderBySemesterNumber(UUID studentId);
    Optional<SemesterGpa> findByStudentIdAndSemesterNumber(UUID studentId, int semesterNumber);
}
