package com.futuretech.canteen.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.canteen.application.CanteenService;
import com.futuretech.canteen.domain.MenuItem;
import com.futuretech.canteen.domain.Order;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/canteen")
public class CanteenViewController {

    private final CanteenService canteenService;
    private final StudentService studentService;
    private final UserRepository userRepository;

    public CanteenViewController(CanteenService canteenService, StudentService studentService, UserRepository userRepository) {
        this.canteenService = canteenService;
        this.studentService = studentService;
        this.userRepository = userRepository;
    }

    private java.util.Optional<User> resolveCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return java.util.Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName());
    }

    @GetMapping("/menu")
    public String canteenMenu(Model model, Authentication authentication) {
        try {
            Map<String, Object> menuData = new HashMap<>();
            
            // Get real menu items from database
            List<MenuItem> menuItems = canteenService.getAllMenuItems();
            menuData.put("menuItems", menuItems);
            menuData.put("totalItems", menuItems.size());
            menuData.put("availableItems", menuItems.stream().filter(MenuItem::isAvailable).count());
            resolveCurrentUser(authentication)
                    .flatMap(appUser -> studentService.getStudentByUserId(appUser.getId()))
                    .ifPresent(student -> model.addAttribute("studentId", student.getId()));
            
            model.addAttribute("menuData", menuData);
            return "canteen/menu";
        } catch (Exception e) {
            // On error, return empty data instead of mock
            Map<String, Object> menuData = new HashMap<>();
            menuData.put("menuItems", List.of());
            menuData.put("totalItems", 0);
            menuData.put("availableItems", 0);
            model.addAttribute("menuData", menuData);
            return "canteen/menu";
        }
    }

    @GetMapping("/dashboard")
    public String canteenDashboard() {
        return "canteen/dashboard";
    }

    @GetMapping("/orders")
    public String canteenOrders(Model model, Authentication authentication) {
        try {
            Map<String, Object> orderData = new HashMap<>();
            
            // Get real order data from database
            java.util.Optional<User> userOpt = resolveCurrentUser(authentication);
            if (userOpt.isPresent()) {
                try {
                    java.util.Optional<Student> studentOpt = studentService.getStudentByUserId(userOpt.get().getId());
                    if (studentOpt.isPresent()) {
                        Student student = studentOpt.get();
                        List<Order> orders = canteenService.getOrdersByStudent(student.getId());
                        model.addAttribute("studentId", student.getId());
                        
                        orderData.put("totalOrders", orders.size());
                        orderData.put("pendingOrders", orders.stream().filter(o -> "PENDING".equals(o.getStatus())).count());
                        orderData.put("completedOrders", orders.stream().filter(o -> "COMPLETED".equals(o.getStatus())).count());
                        orderData.put("orders", orders);
                    } else {
                        // Student not found - return empty data
                        orderData.put("totalOrders", 0);
                        orderData.put("pendingOrders", 0);
                        orderData.put("completedOrders", 0);
                        orderData.put("orders", List.of());
                    }
                } catch (Exception e) {
                    // On error, return empty data
                    orderData.put("totalOrders", 0);
                    orderData.put("pendingOrders", 0);
                    orderData.put("completedOrders", 0);
                    orderData.put("orders", List.of());
                }
            } else {
                // User not authenticated
                orderData.put("totalOrders", 0);
                orderData.put("pendingOrders", 0);
                orderData.put("completedOrders", 0);
                orderData.put("orders", List.of());
            }
            
            model.addAttribute("orderData", orderData);
            return "canteen/orders";
        } catch (Exception e) {
            // On error, return empty data instead of mock
            Map<String, Object> orderData = new HashMap<>();
            orderData.put("totalOrders", 0);
            orderData.put("pendingOrders", 0);
            orderData.put("completedOrders", 0);
            orderData.put("orders", List.of());
            model.addAttribute("orderData", orderData);
            return "canteen/orders";
        }
    }
}
