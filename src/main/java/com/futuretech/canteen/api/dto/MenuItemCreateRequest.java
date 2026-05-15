package com.futuretech.canteen.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MenuItemCreateRequest(
    @NotBlank(message = "Item name is required")
    String name,
    
    String description,
    
    @NotBlank(message = "Category is required")
    String category,
    
    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    BigDecimal price,
    
    boolean available,
    
    @Min(value = 1, message = "Preparation time must be at least 1 minute")
    Integer preparationTimeMinutes
) {
    public String imageUrl() {
        return null; // Image upload is handled separately, so this field is not included in the create request
    }
}
