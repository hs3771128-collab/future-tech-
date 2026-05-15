package com.futuretech.canteen.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record OrderDTO(
    UUID id,
    UUID studentId,
    Set<UUID> menuItemIds,
    String orderType,
    String paymentMode,
    String deliveryAddress,
    BigDecimal totalAmount,
    String status,
    String paymentReference,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
