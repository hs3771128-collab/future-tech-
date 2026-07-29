package com.futuretech.shared.initializer;

import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.generator.domain.Region;
import com.futuretech.generator.infrastructure.persistence.RegionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@Order(2)
@Profile("dev")
public class CounselorRegionInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CounselorRegionInitializer.class);

    @Value("${app.default-password:}")
    private String configuredPassword;

    private String defaultPasswordEncoded;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RegionRepository regionRepository;
    private final PasswordEncoder passwordEncoder;

    public CounselorRegionInitializer(UserRepository userRepository, RoleRepository roleRepository,
                                      RegionRepository regionRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.regionRepository = regionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        resolveDefaultPassword();
        initializeCounselorUser();
        initializeRegion();
    }

    private void resolveDefaultPassword() {
        String rawPassword;
        if (configuredPassword != null && !configuredPassword.isBlank()) {
            rawPassword = configuredPassword;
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

    private void initializeCounselorUser() {
        String email = "counselor@futuretech.edu";
        Optional<User> existing = userRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent()) {
            log.info("Counselor user already exists ({}), skipping creation.", email);
            return;
        }
        log.info("Creating default counselor user...");
        Role counselorRole = roleRepository.findByName("ADMISSION_COUNSELOR")
                .orElseThrow(() -> new RuntimeException("ADMISSION_COUNSELOR role not found"));
        Set<Role> roles = new HashSet<>();
        roles.add(counselorRole);
        User counselor = new User();
        counselor.setUsername("counselor");
        counselor.setEmail(email);
        counselor.setPassword(defaultPasswordEncoded);
        counselor.setEnabled(true);
        for (Role role : roles) {
            counselor.addRole(role);
        }
        userRepository.save(counselor);
        log.info("Default counselor user created: {}", email);
    }

    private void initializeRegion() {
        String regionName = "North Punjab";
        List<Region> existing = regionRepository.findAllByOrderByRegionNameAsc();
        boolean alreadyExists = existing.stream().anyMatch(r -> regionName.equalsIgnoreCase(r.getRegionName()));
        if (alreadyExists) {
            log.info("Region '{}' already exists, skipping creation.", regionName);
            return;
        }
        Optional<User> counselorOpt = userRepository.findByEmailIgnoreCase("counselor@futuretech.edu");
        if (counselorOpt.isEmpty()) {
            log.warn("Counselor user not found, skipping region creation.");
            return;
        }
        User counselor = counselorOpt.get();
        Region region = Region.builder()
                .regionName(regionName)
                .territory("Lahore")
                .active(true)
                .assignedTo(counselor)
                .build();
        regionRepository.save(region);
        log.info("Region '{}' created and assigned to counselor {} (id={})", regionName, counselor.getEmail(), counselor.getId());
    }
}
