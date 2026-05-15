package com.futuretech.canteen.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record MenuItemDTO(
    UUID id,
    String name,
    String description,
    String category,
    BigDecimal price,
    boolean available,
    Integer preparationTimeMinutes,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public MenuItemDTO(UUID id, String name, String description, BigDecimal price, String category, boolean available, String imageUrl) {
        this(id, name, description, category, price, available, null, null, null);
    }
}
