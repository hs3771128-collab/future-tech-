package com.futuretech.shared.api.controller;

import com.futuretech.academics.application.FeatureService;
import com.futuretech.academics.domain.UniversityFeature;
import com.futuretech.shared.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/features")
@PreAuthorize("hasAuthority('user:write')")
public class AdminFeatureRestController {

    private final FeatureService featureService;

    public AdminFeatureRestController(FeatureService featureService) {
        this.featureService = featureService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAllFeatures() {
        List<UniversityFeature> features = featureService.getAllFeatures();
        List<Map<String, Object>> list = features.stream().map(f -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId().toString());
            m.put("title", f.getTitle());
            m.put("description", f.getDescription());
            m.put("icon", f.getIcon());
            m.put("sortOrder", f.getSortOrder());
            m.put("active", f.isActive());
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success("Features retrieved", list));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> createFeature(@RequestBody Map<String, String> body) {
        String title = body.get("title");
        if (title == null || title.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Title is required"));
        }
        UniversityFeature feature = featureService.createFeature(
                title,
                body.get("description"),
                body.get("icon"),
                Integer.parseInt(body.getOrDefault("sortOrder", "0"))
        );
        Map<String, Object> result = new HashMap<>();
        result.put("id", feature.getId().toString());
        return ResponseEntity.ok(ApiResponse.success("Feature created", result));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> updateFeature(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        try {
            featureService.updateFeature(id,
                    (String) body.get("title"),
                    (String) body.get("description"),
                    (String) body.get("icon"),
                    Integer.parseInt(String.valueOf(body.getOrDefault("sortOrder", "0"))),
                    Boolean.parseBoolean(String.valueOf(body.getOrDefault("active", "true")))
            );
            return ResponseEntity.ok(ApiResponse.success("Feature updated", null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteFeature(@PathVariable UUID id) {
        try {
            featureService.deleteFeature(id);
            return ResponseEntity.ok(ApiResponse.success("Feature deleted", null));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
