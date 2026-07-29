package com.futuretech.shared.initializer;

import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.canteen.domain.MenuItem;
import com.futuretech.canteen.domain.Order;
import com.futuretech.canteen.infrastructure.persistence.MenuItemRepository;
import com.futuretech.canteen.infrastructure.persistence.OrderRepository;
import com.futuretech.student.domain.Student;
import com.futuretech.student.infrastructure.persistence.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@org.springframework.core.annotation.Order(3)
public class CanteenDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CanteenDataInitializer.class);

    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;

    public CanteenDataInitializer(MenuItemRepository menuItemRepository,
                                   OrderRepository orderRepository,
                                   UserRepository userRepository,
                                   StudentRepository studentRepository) {
        this.menuItemRepository = menuItemRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
    }

    @Override
    public void run(String... args) {
        log.info("Checking canteen data initialization...");

        if (menuItemRepository.count() == 0) {
            log.info("Seeding default canteen menu items...");
            MenuItem item1 = MenuItem.builder()
                    .id(UUID.randomUUID())
                    .name("Chicken Biryani")
                    .description("Traditional Pakistani spiced rice with tender chicken piece served with raita.")
                    .price(new BigDecimal("280.00"))
                    .category("LUNCH")
                    .available(true)
                    .imageUrl("https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=500")
                    .build();

            MenuItem item2 = MenuItem.builder()
                    .id(UUID.randomUUID())
                    .name("Club Sandwich")
                    .description("Classic double-decker sandwich with grilled chicken, egg, cheese, and lettuce.")
                    .price(new BigDecimal("180.00"))
                    .category("BREAKFAST")
                    .available(true)
                    .imageUrl("https://images.unsplash.com/photo-1567234669003-dce7a7a88821?w=500")
                    .build();

            MenuItem item3 = MenuItem.builder()
                    .id(UUID.randomUUID())
                    .name("Beef Burger")
                    .description("Flame-grilled juicy beef patty with caramelised onions, melted cheese, and signature sauce.")
                    .price(new BigDecimal("250.00"))
                    .category("DINNER")
                    .available(true)
                    .imageUrl("https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500")
                    .build();

            MenuItem item4 = MenuItem.builder()
                    .id(UUID.randomUUID())
                    .name("Mango Shake")
                    .description("Freshly blended sweet Sindhri mangoes with premium milk and vanilla ice-cream scoop.")
                    .price(new BigDecimal("120.00"))
                    .category("BEVERAGES")
                    .available(true)
                    .imageUrl("https://images.unsplash.com/photo-1553530979-7ee52a2670c4?w=500")
                    .build();

            menuItemRepository.save(item1);
            menuItemRepository.save(item2);
            menuItemRepository.save(item3);
            menuItemRepository.save(item4);
            log.info("Canteen menu items seeded successfully!");
        }

        Optional<User> studentUserOpt = userRepository.findByEmailIgnoreCase("student@futuretech.edu");
        if (studentUserOpt.isPresent()) {
            User studentUser = studentUserOpt.get();
            UUID studentProfileId = null;

            try {
                Optional<Student> profileOpt = studentRepository.findByUserId(studentUser.getId());
                if (profileOpt.isPresent()) {
                    studentProfileId = profileOpt.get().getId();
                }
            } catch (Exception e) {
                log.warn("findByUserId failed, trying to find existing student by email: {}", e.getMessage());
            }

            if (studentProfileId == null) {
                try {
                    List<Student> allStudents = studentRepository.findAll();
                    for (Student s : allStudents) {
                        if ("student@futuretech.edu".equals(s.getEmail())) {
                            studentProfileId = s.getId();
                            break;
                        }
                    }
                } catch (Exception e) {
                    log.warn("Failed to look up existing student by email: {}", e.getMessage());
                }
            }

            if (studentProfileId == null) {
                log.info("Creating default student profile Ahmad Ali...");
                Student newProfile = Student.builder()
                        .id(UUID.randomUUID())
                        .userId(studentUser.getId())
                        .rollNumber("STU-2026-0001")
                        .name("Ahmad Ali")
                        .email("student@futuretech.edu")
                        .intermediateMarks(new BigDecimal("920.00"))
                        .priorQualification("FSc Pre-Engineering")
                        .age(20)
                        .dateOfBirth(LocalDate.of(2006, 5, 15))
                        .admissionType(AdmissionType.REGULAR)
                        .entrySemester(1)
                        .profileCompleted(true)
                        .gpa(3.85)
                        .completedCredits(18)
                        .phone("+923123456789")
                        .address("House 123, Sector F-11, Islamabad")
                        .build();
                try {
                    Student savedProfile = studentRepository.save(newProfile);
                    studentProfileId = savedProfile.getId();
                    log.info("Default Student profile initialized successfully!");
                } catch (Exception e) {
                    log.warn("Failed to create default student profile (may already exist): {}", e.getMessage());
                    List<Student> allStudents = studentRepository.findAll();
                    for (Student s : allStudents) {
                        if ("student@futuretech.edu".equals(s.getEmail())) {
                            studentProfileId = s.getId();
                            break;
                        }
                    }
                }
            }

            if (orderRepository.count() == 0) {
                log.info("Seeding default canteen orders...");
                List<MenuItem> items = menuItemRepository.findAll();
                if (items.size() >= 4) {
                    MenuItem biryani = items.stream().filter(i -> i.getName().equals("Chicken Biryani")).findFirst().orElse(items.get(0));
                    MenuItem shake = items.stream().filter(i -> i.getName().equals("Mango Shake")).findFirst().orElse(items.get(3));
                    MenuItem sandwich = items.stream().filter(i -> i.getName().equals("Club Sandwich")).findFirst().orElse(items.get(1));
                    MenuItem burger = items.stream().filter(i -> i.getName().equals("Beef Burger")).findFirst().orElse(items.get(2));

                    Order o1 = Order.builder()
                            .id(UUID.randomUUID())
                            .studentId(studentProfileId)
                            .items(Set.of(biryani, shake))
                            .orderType("DINE_IN")
                            .paymentMode("CASH")
                            .totalAmount(biryani.getPrice().add(shake.getPrice()))
                            .status("COMPLETED")
                            .createdAt(LocalDateTime.now())
                            .build();

                    Order o2 = Order.builder()
                            .id(UUID.randomUUID())
                            .studentId(studentProfileId)
                            .items(Set.of(sandwich))
                            .orderType("TAKEAWAY")
                            .paymentMode("DIGITAL_WALLET")
                            .totalAmount(sandwich.getPrice())
                            .status("PREPARING")
                            .createdAt(LocalDateTime.now())
                            .build();

                    Order o3 = Order.builder()
                            .id(UUID.randomUUID())
                            .studentId(studentProfileId)
                            .items(Set.of(burger))
                            .orderType("DELIVERY")
                            .paymentMode("CARD")
                            .deliveryAddress("Hostel Room 14, Future Tech Campus")
                            .totalAmount(burger.getPrice())
                            .status("PENDING")
                            .createdAt(LocalDateTime.now())
                            .build();

                    orderRepository.save(o1);
                    orderRepository.save(o2);
                    orderRepository.save(o3);
                    log.info("Canteen orders seeded successfully!");
                }
            }
        }
        log.info("Canteen data initialization completed!");
    }
}
