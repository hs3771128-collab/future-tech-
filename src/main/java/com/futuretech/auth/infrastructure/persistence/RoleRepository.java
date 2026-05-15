package com.futuretech.auth.infrastructure.persistence;

import com.futuretech.auth.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface RoleRepository extends JpaRepository<Role, UUID> {

    /**
     * Finds a role by its name.
     * Uses a custom query to ensure we handle case-sensitivity if needed,
     * though standard naming convention is usually UPPERCASE.
     */
    Optional<Role> findByName(String name);

    /**
     * Efficiently checks existence.
     */
    boolean existsByName(String name);

    /**
     * SENIOR DEV ADDITION: Bulk lookup.
     * Used during Data Seeding or Multi-role assignments to avoid N+1 query problems.
     */
    List<Role> findByNameIn(Set<String> names);

    /**
     * SENIOR DEV ADDITION: Native query fallback for Oracle.
     * Sometimes JpaRepository struggles with Oracle-specific schemas.
     */
    @Query("SELECT r FROM Role r WHERE UPPER(r.name) = UPPER(:name)")
    Optional<Role> findByNameIgnoreCase(@Param("name") String name);
}