package com.futuretech.shared.initializer;

import com.futuretech.auth.domain.Authority;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.AuthorityRepository;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.lecturer.domain.Lecturer;
import com.futuretech.lecturer.infrastructure.persistence.LecturerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Order(1)
public class RoleAndUserInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RoleAndUserInitializer.class);

    @Value("${app.default-password:}")
    private String configuredPassword;

    private String defaultPasswordEncoded;

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LecturerRepository lecturerRepository;
    private final AuthorityRepository authorityRepository;

    public RoleAndUserInitializer(RoleRepository roleRepository,
                                   UserRepository userRepository,
                                   PasswordEncoder passwordEncoder,
                                   LecturerRepository lecturerRepository,
                                   AuthorityRepository authorityRepository) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.lecturerRepository = lecturerRepository;
        this.authorityRepository = authorityRepository;
    }

    @Override
    public void run(String... args) {
        resolveDefaultPassword();
        initializeRoles();
        initializeAuthorities();
        assignAuthoritiesToRoles();
        initializeAdminUser();
        initializeStudentUser();
        initializeLecturerUser();
        initializeFinanceAdmin();
        initializeCanteenManager();
        initializeHelpdeskUser();
        encodeExistingPasswords();
    }

    private void resolveDefaultPassword() {
        String rawPassword;
        if (configuredPassword != null && !configuredPassword.isBlank()) {
            rawPassword = configuredPassword;
            log.info("Using configured default password for dev users.");
        } else {
            rawPassword = generateRandomPassword();
            log.info("No 'app.default-password' configured. Generated random dev password: {}", rawPassword);
        }
        defaultPasswordEncoded = passwordEncoder.encode(rawPassword);
    }

    private String generateRandomPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private void initializeRoles() {
        log.info("Checking roles initialization...");
        Set<String> requiredRoles = Set.of(
            Role.STUDENT, Role.ADMIN, Role.FINANCE,
            Role.CANTEEN_STAFF, Role.STAFF, Role.LECTURER,
            Role.LEAD_GENERATOR, Role.ADMISSION_COUNSELOR,Role.HELPDESK
        );
        List<Role> existingRoles = roleRepository.findByNameIn(requiredRoles);
        Set<String> existingRoleNames = new HashSet<>();
        for (Role role : existingRoles) {
            existingRoleNames.add(role.getName().toUpperCase());
        }
        requiredRoles.stream()
                .filter(roleName -> !existingRoleNames.contains(roleName))
                .forEach(roleName -> {
                    try {
                        Role role = new Role(roleName);
                        roleRepository.save(role);
                        log.info("Created {} role", roleName);
                    } catch (Exception e) {
                        log.warn("Could not create role {} (may already exist): {}", roleName, e.getMessage());
                    }
                });
        log.info("Roles initialization completed!");
    }

    private void initializeAdminUser() {
        if (!userRepository.existsByUsername("admin")) {
            log.info("Creating default admin user...");
            Role adminRole = roleRepository.findByName("ADMIN")
                    .orElseThrow(() -> new RuntimeException("ADMIN role not found"));
            Set<Role> roles = new HashSet<>();
            roles.add(adminRole);
            User adminUser = new User();
            adminUser.setUsername("admin");
            adminUser.setEmail("admin@futuretech.edu");
            adminUser.setPassword(defaultPasswordEncoded);
            adminUser.setEnabled(true);
            for (Role role : roles) {
                adminUser.addRole(role);
            }
            userRepository.save(adminUser);
            log.info("Default admin user created successfully!");
            log.info("Username: admin");
        } else {
            log.info("Admin user already exists, skipping creation.");
        }
    }

    private void initializeStudentUser() {
        if (!userRepository.existsByUsername("student")) {
            log.info("Creating default student user...");
            Role studentRole = roleRepository.findByName("STUDENT")
                    .orElseThrow(() -> new RuntimeException("STUDENT role not found"));
            Set<Role> roles = new HashSet<>();
            roles.add(studentRole);
            User studentUser = new User();
            studentUser.setUsername("student");
            studentUser.setEmail("student@futuretech.edu");
            studentUser.setPassword(defaultPasswordEncoded);
            studentUser.setEnabled(true);
            for (Role role : roles) {
                studentUser.addRole(role);
            }
            userRepository.save(studentUser);
            log.info("Default student user created successfully!");
            log.info("Username: student");
        } else {
            log.info("Student user already exists, skipping creation.");
        }
    }

    private void initializeLecturerUser() {
        if (!userRepository.existsByUsername("lecturer")) {
            log.info("Creating default lecturer user...");
            Role lecturerRole = roleRepository.findByName("LECTURER")
                    .orElseThrow(() -> new RuntimeException("LECTURER role not found"));
            Set<Role> roles = new HashSet<>();
            roles.add(lecturerRole);
            User lecturerUser = new User();
            lecturerUser.setUsername("lecturer");
            lecturerUser.setEmail("lecturer@futuretech.edu");
            lecturerUser.setPassword(defaultPasswordEncoded);
            lecturerUser.setEnabled(true);
            for (Role role : roles) {
                lecturerUser.addRole(role);
            }
            User savedUser = userRepository.save(lecturerUser);
            log.info("Default lecturer user created successfully!");
            Lecturer profile = Lecturer.builder()
                    .userId(savedUser.getId())
                    .name("Dr. Ali Khan")
                    .email("lecturer@futuretech.edu")
                    .department("Computer Science")
                    .designation("Senior Professor")
                    .phone("+923001234567")
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .build();
            lecturerRepository.saveAndFlush(profile);
            log.info("Default Lecturer Profile initialized successfully!");
        } else {
            log.info("Lecturer user already exists, skipping creation.");
        }
    }

    private void initializeFinanceAdmin() {
        if (userRepository.findByEmailIgnoreCase("finance@futuretech.edu").isPresent()) return;
        User user = new User();
        user.setUsername("finance@futuretech.edu");
        user.setEmail("finance@futuretech.edu");
        user.setPassword(defaultPasswordEncoded);
        user.setEnabled(true);
        Role role = roleRepository.findByName("FINANCE")
                .orElseThrow(() -> new IllegalStateException("FINANCE role not found"));
        user.addRole(role);
        userRepository.save(user);
    }

    private void initializeCanteenManager() {
        if (userRepository.findByEmailIgnoreCase("canteen@futuretech.edu").isPresent()) return;
        User user = new User();
        user.setUsername("canteen@futuretech.edu");
        user.setEmail("canteen@futuretech.edu");
        user.setPassword(defaultPasswordEncoded);
        user.setEnabled(true);
        Role role = roleRepository.findByName("CANTEEN_STAFF")
                .orElseThrow(() -> new IllegalStateException("CANTEEN_STAFF role not found"));
        user.addRole(role);
        userRepository.save(user);
    }

    private void initializeHelpdeskUser() {
        if (userRepository.findByEmailIgnoreCase("helpdesk@futuretech.edu").isPresent()) return;
        User user = new User();
        user.setUsername("helpdesk@futuretech.edu");
        user.setEmail("helpdesk@futuretech.edu");
        user.setPassword(defaultPasswordEncoded);
        user.setEnabled(true);
        Role role = roleRepository.findByName("HELPDESK")
                .orElseThrow(() -> new IllegalStateException("HELPDESK role not found"));
        user.addRole(role);
        userRepository.save(user);
        log.info("Default HELPDESK user created successfully!");
        log.info("Username: helpdesk@futuretech.edu");
    }

    private void encodeExistingPasswords() {
        log.info("Checking existing user passwords...");
        userRepository.findAll().forEach(user -> {
            String currentPassword = user.getPassword();
            if (currentPassword != null && !currentPassword.startsWith("$2")) {
                log.info("Encoding password for user: {}", user.getUsername());
                user.setPassword(passwordEncoder.encode(currentPassword));
                userRepository.save(user);
            }
        });
        log.info("Password encoding check completed.");
    }

    private void initializeAuthorities() {
        log.info("Checking authorities initialization...");
        Map<String, String> authorities = Map.ofEntries(
            Map.entry("lead:read", "View leads"),
            Map.entry("lead:write", "Create/update leads"),
            Map.entry("followup:read", "View follow-ups"),
            Map.entry("followup:write", "Add follow-ups"),
            Map.entry("target:read", "View targets"),
            Map.entry("notification:read", "View notifications"),
            Map.entry("profile:read", "View profile"),
            Map.entry("profile:write", "Update profile"),
            Map.entry("student:read", "View students"),
            Map.entry("student:write", "Create/update students"),
            Map.entry("finance:read", "View finances"),
            Map.entry("finance:write", "Manage finances"),
            Map.entry("enrollment:read", "View enrollments"),
            Map.entry("enrollment:write", "Manage enrollments"),
            Map.entry("academics:read", "View academics"),
            Map.entry("academics:write", "Manage academics"),
            Map.entry("user:read", "View users"),
            Map.entry("user:write", "Manage users"),
            Map.entry("reports:read", "View reports"),
            Map.entry("canteen:read", "View canteen"),
            Map.entry("canteen:write", "Manage canteen"),
            Map.entry("admin:write", "Admin operations"),
            Map.entry("exam:read", "View exams"),
            Map.entry("exam:write", "Manage exams"),
            Map.entry("attendance:read", "View attendance"),
            Map.entry("attendance:write", "Manage attendance"),
                Map.entry("helpdesk:create", "Create and view own support tickets"),
                Map.entry("helpdesk:read", "View all support tickets"),
                Map.entry("helpdesk:manage", "Resolve, comment on support tickets")
        );
        authorities.forEach((name, desc) -> {
            if (!authorityRepository.existsByName(name)) {
                Authority authority = Authority.builder().name(name).description(desc).build();
                authorityRepository.save(authority);
                log.info("Created authority: {}", name);
            }
        });
        log.info("Authorities initialization completed!");
    }

    private void assignAuthoritiesToRoles() {
        log.info("Assigning authorities to roles...");

        Map<String, List<String>> roleAuthorities = Map.ofEntries(
            Map.entry("ADMIN", List.of("lead:read", "lead:write", "followup:read", "followup:write",
                "target:read", "notification:read", "profile:read", "profile:write",
                "student:read", "student:write", "finance:read", "finance:write",
                "enrollment:read", "enrollment:write", "academics:read", "academics:write",
                "user:read", "user:write", "reports:read", "canteen:read", "canteen:write",
                "admin:write")),
            Map.entry("HELPDESK", List.of("helpdesk:read", "helpdesk:manage",
                "notification:read", "profile:read", "profile:write")),
            Map.entry("LEAD_GENERATOR", List.of("lead:read", "lead:write", "notification:read", "profile:read",
                "helpdesk:create")),
            Map.entry("ADMISSION_COUNSELOR", List.of("lead:read", "lead:write", "followup:read",
                "followup:write", "target:read", "notification:read",
                "helpdesk:create")),
            Map.entry("LECTURER", List.of("profile:read", "notification:read", "exam:read", "exam:write",
                "attendance:read", "attendance:write", "student:read",
                "helpdesk:create")),
            Map.entry("STUDENT", List.of("profile:read", "profile:write", "notification:read",
                "enrollment:read", "enrollment:write", "finance:read", "canteen:read", "canteen:write",
                "helpdesk:create")),
            Map.entry("FINANCE", List.of("finance:read", "finance:write", "profile:read", "notification:read")),
            Map.entry("CANTEEN_STAFF", List.of("canteen:read", "canteen:write", "profile:read", "notification:read"))
        );

        roleAuthorities.forEach((roleName, authNames) -> {
            roleRepository.findByName(roleName).ifPresent(role -> {
                boolean[] modified = {false};
                for (String authName : authNames) {
                    authorityRepository.findByName(authName).ifPresent(authority -> {
                        if (role.getAuthorities().add(authority)) {
                            modified[0] = true;
                        }
                    });
                }
                if (modified[0]) {
                    try {
                        roleRepository.save(role);
                        log.info("Assigned authorities to role: {}", roleName);
                    } catch (Exception e) {
                        log.warn("Could not update authorities for role {}: {}", roleName, e.getMessage());
                    }
                }
            });
        });
        log.info("Authority-role assignments completed!");
    }
}
