package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.CannedResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CannedResponseRepository extends JpaRepository<CannedResponse, UUID> {
    List<CannedResponse> findAllByOrderByTitleAsc();
    List<CannedResponse> findByCategoryOrderByTitleAsc(String category);
}
