package com.futuretech.auth.infrastructure;

import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        initializeRoles();
        initializeAdminUser();
        initializeStudentUser();
        encodeExistingPasswords();
    }

    private void initializeRoles() {
        System.out.println("Checking roles initialization...");
        
        // Define all required roles
        Set<String> requiredRoles = Set.of(
            Role.STUDENT,
            Role.ADMIN,
            Role.FINANCE,
            Role.CANTEEN_STAFF,
            Role.STAFF
        );
        
        // Efficient bulk lookup to find existing roles
        List<Role> existingRoles = roleRepository.findByNameIn(requiredRoles);
        Set<String> existingRoleNames = new HashSet<>();
        for (Role role : existingRoles) {
            existingRoleNames.add(role.getName());
        }
        
        // Create only missing roles
        requiredRoles.stream()
                .filter(roleName -> !existingRoleNames.contains(roleName))
                .forEach(roleName -> {
                    Role role = new Role(roleName);
                    roleRepository.save(role);
                    System.out.println("Created " + roleName + " role");
                });
        
        System.out.println("Roles initialization completed!");
    }

    private void initializeAdminUser() {
        if (!userRepository.existsByUsername("admin")) {
            System.out.println("Creating default admin user...");
            
            // Get ADMIN role
            Role adminRole = roleRepository.findByName("ADMIN")
                    .orElseThrow(() -> new RuntimeException("ADMIN role not found"));
            
            Set<Role> roles = new HashSet<>();
            roles.add(adminRole);
            
            User adminUser = new User();
            adminUser.setUsername("admin");
            adminUser.setEmail("admin@futuretech.edu");
            adminUser.setPassword(passwordEncoder.encode("password"));
            adminUser.setEnabled(true);
            for (Role role : roles) {
                adminUser.addRole(role);
            }

            userRepository.save(adminUser);
            System.out.println("Default admin user created successfully!");
            System.out.println("Username: admin");
            System.out.println("Password: password");
        } else {
            System.out.println("Admin user already exists, skipping creation.");
        }
    }

    private void initializeStudentUser() {
        if (!userRepository.existsByUsername("student")) {
            System.out.println("Creating default student user...");
            
            // Get STUDENT role
            Role studentRole = roleRepository.findByName("STUDENT")
                    .orElseThrow(() -> new RuntimeException("STUDENT role not found"));
            
            Set<Role> roles = new HashSet<>();
            roles.add(studentRole);
            
            User studentUser = new User();
            studentUser.setUsername("student");
            studentUser.setEmail("student@futuretech.edu");
            studentUser.setPassword(passwordEncoder.encode("password"));
            studentUser.setEnabled(true);
            for (Role role : roles) {
                studentUser.addRole(role);
            }

            userRepository.save(studentUser);
            System.out.println("Default student user created successfully!");
            System.out.println("Username: student");
            System.out.println("Password: password");
        } else {
            System.out.println("Student user already exists, skipping creation.");
        }
    }

    private void encodeExistingPasswords() {
        System.out.println("Checking existing user passwords...");
        userRepository.findAll().forEach(user -> {
            String currentPassword = user.getPassword();
            // Check if password is not already BCrypt encoded (BCrypt hashes start with $2a$, $2b$, or $2y$)
            if (currentPassword != null && !currentPassword.startsWith("$2")) {
                System.out.println("Encoding password for user: " + user.getUsername());
                user.setPassword(passwordEncoder.encode(currentPassword));
                userRepository.save(user);
            }
        });
        System.out.println("Password encoding check completed.");
    }
}
