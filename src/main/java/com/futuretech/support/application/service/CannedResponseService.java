package com.futuretech.support.application.service;

import com.futuretech.support.domain.entity.CannedResponse;
import com.futuretech.support.infrastructure.persistence.CannedResponseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CannedResponseService {

    private final CannedResponseRepository repository;

    public CannedResponseService(CannedResponseRepository repository) {
        this.repository = repository;
    }

    public List<CannedResponse> getAll() {
        return repository.findAllByOrderByTitleAsc();
    }

    public List<CannedResponse> getByCategory(String category) {
        return repository.findByCategoryOrderByTitleAsc(category);
    }

    @Transactional
    public CannedResponse create(String title, String body, String category, UUID createdBy) {
        return repository.save(CannedResponse.builder()
                .title(title).body(body).category(category).createdBy(createdBy).build());
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
