package com.futuretech.lecturer.infrastructure.persistence;

import com.futuretech.lecturer.domain.Lecturer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LecturerRepository extends JpaRepository<Lecturer, UUID> {
    Optional<Lecturer> findByUserId(UUID userId);
    Optional<Lecturer> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
