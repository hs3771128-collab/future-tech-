package com.futuretech.generator.application;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.generator.domain.Region;
import com.futuretech.generator.infrastructure.persistence.RegionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class RegionService {

    private final RegionRepository regionRepository;
    private final UserRepository userRepository;

    public RegionService(RegionRepository regionRepository, UserRepository userRepository) {
        this.regionRepository = regionRepository;
        this.userRepository = userRepository;
    }

    public List<Region> getAllRegions() {
        return regionRepository.findAllByOrderByRegionNameAsc();
    }

    public Region getRegion(UUID id) {
        return regionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Region not found: " + id));
    }

    public Region createRegion(String regionName, String territory, UUID assignedToId) {
        Region.RegionBuilder builder = Region.builder().regionName(regionName).territory(territory).active(true);
        if (assignedToId != null) {
            builder.assignedTo(userRepository.findById(assignedToId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found: " + assignedToId)));
        }
        return regionRepository.save(builder.build());
    }

    public Region updateRegion(UUID id, String regionName, String territory, boolean active, UUID assignedToId) {
        Region region = getRegion(id);
        region.setRegionName(regionName);
        region.setTerritory(territory);
        region.setActive(active);
        if (assignedToId != null) {
            region.setAssignedTo(userRepository.findById(assignedToId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found: " + assignedToId)));
        } else {
            region.setAssignedTo(null);
        }
        return regionRepository.save(region);
    }

    public void deleteRegion(UUID id) {
        regionRepository.deleteById(id);
    }

    public List<Region> getRegionsByCounselor(UUID counselorId) {
        return regionRepository.findByAssignedToId(counselorId);
    }
}
