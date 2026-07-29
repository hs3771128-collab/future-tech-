package com.futuretech.canteen.application.mapper;

import com.futuretech.canteen.api.dto.MenuItemCreateRequest;
import com.futuretech.canteen.api.dto.MenuItemDTO;
import com.futuretech.canteen.api.dto.OrderDTO;
import com.futuretech.canteen.domain.MenuItem;
import com.futuretech.canteen.domain.Order;
import com.futuretech.student.application.StudentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class CanteenMapper {

    private static final Logger log = LoggerFactory.getLogger(CanteenMapper.class);

    private CanteenMapper() {}

    public static MenuItemDTO toMenuItemDTO(MenuItem item) {
        return new MenuItemDTO(
            item.getId(),
            item.getName(),
            item.getDescription(),
            item.getPrice(),
            item.getCategory(),
            item.isAvailable(),
            item.getImageUrl()
        );
    }

    public static MenuItem toMenuItemEntity(MenuItemCreateRequest request) {
        MenuItem item = new MenuItem();
        item.setName(request.name());
        item.setDescription(request.description());
        item.setPrice(request.price());
        item.setCategory(request.category());
        item.setAvailable(request.available());
        item.setImageUrl(request.imageUrl());
        return item;
    }

    public static OrderDTO toOrderDTO(Order order, StudentService studentService) {
        Set<UUID> menuItemIds = Set.of();
        String studentName = "Unknown";
        String studentRollNumber = "";
        try {
            if (order.getItems() != null) {
                menuItemIds = order.getItems().stream().map(MenuItem::getId).collect(Collectors.toSet());
            }
            var studentOpt = studentService.findStudentById(order.getStudentId());
            if (studentOpt.isPresent()) {
                var student = studentOpt.get();
                studentName = student.getName();
                studentRollNumber = student.getRollNumber();
            }
        } catch (Exception e) {
            log.warn("Failed to map order {} to DTO: {}", order.getId(), e.getMessage());
        }

        return new OrderDTO(
            order.getId(),
            order.getStudentId(),
            studentName,
            studentRollNumber,
            menuItemIds,
            order.getOrderType(),
            order.getPaymentMode(),
            order.getDeliveryAddress(),
            order.getTotalAmount(),
            order.getStatus(),
            order.getOrderReference(),
            order.getPaymentReference(),
            order.getReceiptUrl(),
            order.getCreatedAt(),
            order.getUpdatedAt()
        );
    }
}
