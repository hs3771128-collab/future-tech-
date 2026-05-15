package com.futuretech.academics.infrastructure.persistence;

import com.futuretech.academics.domain.AcademicProgram;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AcademicProgramRepository extends JpaRepository<AcademicProgram, UUID> {
    Optional<AcademicProgram> findByProgramCode(String programCode);
    List<AcademicProgram> findByActiveTrue();
}
