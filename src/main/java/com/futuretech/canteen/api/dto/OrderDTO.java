package com.futuretech.canteen.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record OrderDTO(
    UUID id,
    UUID studentId,
    String studentName,
    String studentRollNumber,
    Set<UUID> menuItemIds,
    String orderType,
    String paymentMode,
    String deliveryAddress,
    BigDecimal totalAmount,
    String status,
    String orderReference,
    String paymentReference,
    String receiptUrl,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
