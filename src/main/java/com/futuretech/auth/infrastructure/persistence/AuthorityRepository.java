package com.futuretech.auth.infrastructure.persistence;

import com.futuretech.auth.domain.Authority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuthorityRepository extends JpaRepository<Authority, UUID> {

    boolean existsByName(String name);

    Optional<Authority> findByName(String name);
}
