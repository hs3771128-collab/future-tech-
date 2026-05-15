package com.futuretech.canteen.application;

import com.futuretech.canteen.domain.MenuItem;
import com.futuretech.canteen.domain.Order;
import com.futuretech.canteen.infrastructure.persistence.MenuItemRepository;
import com.futuretech.canteen.infrastructure.persistence.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class CanteenService {

    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;

    public CanteenService(MenuItemRepository menuItemRepository, OrderRepository orderRepository) {
        this.menuItemRepository = menuItemRepository;
        this.orderRepository = orderRepository;
    }

    // Menu Item Operations
    public MenuItem createMenuItem(MenuItem item) {
        return menuItemRepository.save(item);
    }

    public MenuItem getMenuItemById(UUID id) {
        return menuItemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found: " + id));
    }

    public List<MenuItem> getAllMenuItems() {
        return menuItemRepository.findAll();
    }

    public List<MenuItem> getAvailableMenuItems() {
        return menuItemRepository.findByAvailableTrue();
    }

    public List<MenuItem> getItemsByCategory(String category) {
        return menuItemRepository.findByCategory(category);
    }

    public MenuItem updateMenuItem(UUID id, MenuItem itemDetails) {
        MenuItem item = getMenuItemById(id);
        item.setName(itemDetails.getName());
        item.setDescription(itemDetails.getDescription());
        item.setPrice(itemDetails.getPrice());
        item.setCategory(itemDetails.getCategory());
        item.setAvailable(itemDetails.isAvailable());
        item.setImageUrl(itemDetails.getImageUrl());
        return menuItemRepository.save(item);
    }

    public void deleteMenuItem(UUID id) {
        MenuItem item = getMenuItemById(id);
        menuItemRepository.delete(item);
    }

    // Order Operations
    public Order placeOrder(UUID studentId, Set<UUID> menuItemIds, String orderType, 
                          String paymentMode, String deliveryAddress) {
        // CRITICAL: Use HashSet instead of Set.copyOf() to create a MUTABLE collection
        // Hibernate needs to modify the collection during merge operations
        Set<MenuItem> items = new HashSet<>(menuItemRepository.findAllById(menuItemIds));
        
        BigDecimal totalAmount = items.stream()
                .map(MenuItem::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        Order order = new Order();
        order.setStudentId(studentId);
        order.setItems(items);
        order.setOrderType(orderType);
        order.setPaymentMode(paymentMode);
        order.setDeliveryAddress(deliveryAddress);
        order.setTotalAmount(totalAmount);
        order.setStatus("PENDING");
        order.setCreatedAt(LocalDateTime.now());
        
        return orderRepository.save(order);
    }

    public Order getOrderById(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));
    }

    public List<Order> getOrdersByStudent(UUID studentId) {
        return orderRepository.findByStudentIdOrderByCreatedAtDesc(studentId);
    }

    public List<Order> getOrdersByStatus(String status) {
        return orderRepository.findByStatus(status);
    }

    public Order updateOrderStatus(UUID orderId, String status) {
        Order order = getOrderById(orderId);
        order.setStatus(status);
        return orderRepository.save(order);
    }

    public Order markPayment(UUID orderId, String paymentReference) {
        Order order = getOrderById(orderId);
        order.setPaymentReference(paymentReference);
        if ("PENDING".equals(order.getStatus())) {
            order.setStatus("PAID");
        }
        return orderRepository.save(order);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }
}
