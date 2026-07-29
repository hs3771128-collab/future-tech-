package com.futuretech.academics.application;

import com.futuretech.academics.domain.UniversityFeature;
import com.futuretech.academics.infrastructure.persistence.UniversityFeatureRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FeatureService {

    private final UniversityFeatureRepository repository;

    public FeatureService(UniversityFeatureRepository repository) {
        this.repository = repository;
    }

    public List<UniversityFeature> getActiveFeatures() {
        return repository.findByActiveTrueOrderBySortOrder();
    }

    public List<UniversityFeature> getAllFeatures() {
        return repository.findAllByOrderBySortOrder();
    }

    public UniversityFeature createFeature(String title, String description, String icon, int sortOrder) {
        UniversityFeature feature = new UniversityFeature();
        feature.setTitle(title);
        feature.setDescription(description);
        feature.setIcon(icon);
        feature.setSortOrder(sortOrder);
        feature.setActive(true);
        return repository.save(feature);
    }

    public UniversityFeature updateFeature(UUID id, String title, String description, String icon, int sortOrder, boolean active) {
        UniversityFeature feature = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Feature not found with id: " + id));
        feature.setTitle(title);
        feature.setDescription(description);
        feature.setIcon(icon);
        feature.setSortOrder(sortOrder);
        feature.setActive(active);
        return repository.save(feature);
    }

    public void deleteFeature(UUID id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("Feature not found with id: " + id);
        }
        repository.deleteById(id);
    }
}
