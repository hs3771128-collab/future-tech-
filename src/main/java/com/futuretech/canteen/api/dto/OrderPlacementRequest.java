package com.futuretech.canteen.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

public record OrderPlacementRequest(
    @NotNull(message = "Student ID is required")
    UUID studentId,
    
    @NotEmpty(message = "At least one menu item must be selected")
    Set<UUID> menuItemIds,
    
    @NotBlank(message = "Order type is required")
    String orderType,
    
    @NotBlank(message = "Payment mode is required")
    String paymentMode,
    
    String deliveryAddress
) {}
