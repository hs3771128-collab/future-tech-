package com.futuretech.canteen.api.controller;

import com.futuretech.shared.api.ApiResponse;
import com.futuretech.canteen.api.dto.OrderDTO;
import com.futuretech.canteen.api.dto.OrderPlacementRequest;
import com.futuretech.canteen.api.dto.MenuItemDTO;
import com.futuretech.canteen.api.dto.MenuItemCreateRequest;
import com.futuretech.canteen.api.dto.OrderStatusUpdateRequest;
import com.futuretech.canteen.api.dto.OrderPaymentRequest;
import com.futuretech.canteen.application.CanteenService;
import com.futuretech.canteen.domain.MenuItem;
import com.futuretech.canteen.domain.Order;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/canteen")
public class CanteenController {

    private final CanteenService canteenService;

    public CanteenController(CanteenService canteenService) {
        this.canteenService = canteenService;
    }

    // Menu Item Endpoints
    @PostMapping("/menu-items")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF')")
    public ResponseEntity<ApiResponse<MenuItemDTO>> createMenuItem(@Valid @RequestBody MenuItemCreateRequest request) {
        MenuItem menuItem = mapToMenuItemEntity(request);
        MenuItem saved = canteenService.createMenuItem(menuItem);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<MenuItemDTO>success("Menu item created successfully", mapToMenuItemDTO(saved)));
    }

    @GetMapping("/menu-items/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<MenuItemDTO>> getMenuItemById(@PathVariable UUID id) {
        MenuItem menuItem = canteenService.getMenuItemById(id);
        return ResponseEntity.ok(ApiResponse.<MenuItemDTO>success("Menu item retrieved successfully", mapToMenuItemDTO(menuItem)));
    }

    @GetMapping("/menu-items")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<MenuItemDTO>>> getAllMenuItems() {
        List<MenuItem> menuItems = canteenService.getAllMenuItems();
        List<MenuItemDTO> dtos = menuItems.stream().map(this::mapToMenuItemDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<MenuItemDTO>>success("Menu items retrieved successfully", dtos));
    }

    @GetMapping("/menu-items/available")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<MenuItemDTO>>> getAvailableMenuItems() {
        List<MenuItem> menuItems = canteenService.getAvailableMenuItems();
        List<MenuItemDTO> dtos = menuItems.stream().map(this::mapToMenuItemDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<MenuItemDTO>>success("Available menu items retrieved successfully", dtos));
    }

    @GetMapping("/menu-items/category/{category}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<MenuItemDTO>>> getItemsByCategory(@PathVariable String category) {
        List<MenuItem> menuItems = canteenService.getItemsByCategory(category);
        List<MenuItemDTO> dtos = menuItems.stream().map(this::mapToMenuItemDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<MenuItemDTO>>success("Menu items retrieved successfully", dtos));
    }

    @PutMapping("/menu-items/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF')")
    public ResponseEntity<ApiResponse<MenuItemDTO>> updateMenuItem(
            @PathVariable UUID id,
            @Valid @RequestBody MenuItemCreateRequest request) {
        MenuItem menuItemDetails = mapToMenuItemEntity(request);
        MenuItem menuItem = canteenService.updateMenuItem(id, menuItemDetails);
        return ResponseEntity.ok(ApiResponse.<MenuItemDTO>success("Menu item updated successfully", mapToMenuItemDTO(menuItem)));
    }

    @DeleteMapping("/menu-items/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF')")
    public ResponseEntity<ApiResponse<Void>> deleteMenuItem(@PathVariable UUID id) {
        canteenService.deleteMenuItem(id);
        return ResponseEntity.ok(ApiResponse.<Void>success("Menu item deleted successfully", null));
    }

    // Order Endpoints
    @PostMapping("/orders")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<OrderDTO>> placeOrder(@Valid @RequestBody OrderPlacementRequest request) {
        Order order = canteenService.placeOrder(
            request.studentId(),
            request.menuItemIds(),
            request.orderType(),
            request.paymentMode(),
            request.deliveryAddress()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<OrderDTO>success("Order placed successfully", mapToOrderDTO(order)));
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<OrderDTO>> getOrderById(@PathVariable UUID id) {
        Order order = canteenService.getOrderById(id);
        return ResponseEntity.ok(ApiResponse.<OrderDTO>success("Order retrieved successfully", mapToOrderDTO(order)));
    }

    @GetMapping("/orders/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getOrdersByStudent(@PathVariable UUID studentId) {
        List<Order> orders = canteenService.getOrdersByStudent(studentId);
        List<OrderDTO> dtos = orders.stream().map(this::mapToOrderDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<OrderDTO>>success("Orders retrieved successfully", dtos));
    }

    @GetMapping("/orders/status/{status}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF')")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getOrdersByStatus(@PathVariable String status) {
        List<Order> orders = canteenService.getOrdersByStatus(status);
        List<OrderDTO> dtos = orders.stream().map(this::mapToOrderDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<OrderDTO>>success("Orders retrieved successfully", dtos));
    }

    @PatchMapping("/orders/{id}/status")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF')")
    public ResponseEntity<ApiResponse<OrderDTO>> updateOrderStatus(
            @PathVariable UUID id,
            @Valid @RequestBody OrderStatusUpdateRequest request) {
        Order order = canteenService.updateOrderStatus(id, request.status());
        return ResponseEntity.ok(ApiResponse.<OrderDTO>success("Order status updated successfully", mapToOrderDTO(order)));
    }

    @PostMapping("/orders/{id}/payment")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<OrderDTO>> markPayment(
            @PathVariable UUID id,
            @Valid @RequestBody OrderPaymentRequest request) {
        Order order = canteenService.markPayment(id, request.paymentReference());
        return ResponseEntity.ok(ApiResponse.<OrderDTO>success("Payment marked successfully", mapToOrderDTO(order)));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CANTEEN_STAFF')")
    public ResponseEntity<ApiResponse<List<OrderDTO>>> getAllOrders() {
        List<Order> orders = canteenService.getAllOrders();
        List<OrderDTO> dtos = orders.stream().map(this::mapToOrderDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<OrderDTO>>success("Orders retrieved successfully", dtos));
    }

    private MenuItemDTO mapToMenuItemDTO(MenuItem item) {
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

    private MenuItem mapToMenuItemEntity(MenuItemCreateRequest request) {
        MenuItem item = new MenuItem();
        item.setName(request.name());
        item.setDescription(request.description());
        item.setPrice(request.price());
        item.setCategory(request.category());
        item.setAvailable(request.available());
        item.setImageUrl(request.imageUrl());
        return item;
    }

    private OrderDTO mapToOrderDTO(Order order) {
        Set<UUID> menuItemIds = order.getItems() != null
            ? order.getItems().stream().map(MenuItem::getId).collect(Collectors.toSet())
            : Set.of();
        
        return new OrderDTO(
            order.getId(),
            order.getStudentId(),
            menuItemIds,
            order.getOrderType(),
            order.getPaymentMode(),
            order.getDeliveryAddress(),
            order.getTotalAmount(),
            order.getStatus(),
            order.getPaymentReference(),
            order.getCreatedAt(),
            order.getUpdatedAt()
        );
    }
}
