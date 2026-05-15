package com.futuretech.academics.infrastructure.persistence;

import com.futuretech.academics.domain.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    // Find by program and subject code
    Optional<Subject> findByProgramIdAndSubjectCode(UUID programId, String subjectCode);
    
    // Find all subjects for a program
    List<Subject> findByProgramId(UUID programId);
    List<Subject> findByProgramIdAndActiveTrue(UUID programId);
    
    // Find subjects by program and semester
    List<Subject> findByProgramIdAndSemesterNumber(UUID programId, int semesterNumber);
    List<Subject> findByProgramIdAndSemesterNumberAndActiveTrue(UUID programId, int semesterNumber);
    
    // Legacy methods (for backward compatibility)
    List<Subject> findBySemesterNumber(int semesterNumber);
    List<Subject> findBySemesterNumberAndActiveTrue(int semesterNumber);
    List<Subject> findByActiveTrue();
}
