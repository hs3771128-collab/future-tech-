package com.futuretech.auth.application;

import com.futuretech.auth.api.dto.SessionCheckResponse;
import com.futuretech.auth.api.dto.RefreshSessionResponse;
import com.futuretech.auth.api.dto.LoginResponse;
import com.futuretech.auth.api.dto.UserDTO;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.domain.exception.*;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.audit.AuditEvent;
import com.futuretech.shared.infrastructure.config.JwtTokenProvider;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class UserManagementService {

    private static final Logger log = LoggerFactory.getLogger(UserManagementService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AccountLockoutService accountLockoutService;
    private final AuditEventPublisher auditEventPublisher;

    public LoginResponse login(String email, String password) {
        String trimmedEmail = email != null ? email.trim() : null;
        User user = userRepository.findByEmailIgnoreCase(trimmedEmail)
            .orElseThrow(InvalidCredentialsException::invalid);

        if (accountLockoutService.isAccountLocked(user.getId().toString())) {
            throw InvalidCredentialsException.invalid();
        }

        if (!passwordEncoder.matches(password, user.getPassword())) {
            accountLockoutService.recordFailedLogin(user.getId().toString(), user.getUsername());
            throw InvalidCredentialsException.invalid();
        }

        if (!user.isEnabled()) {
            throw InvalidCredentialsException.invalid();
        }

        accountLockoutService.resetFailedAttempts(user.getId().toString());

        Set<String> roleNames = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), roleNames.stream().toList());

        return new LoginResponse(user.getId(), user.getUsername(), user.getEmail(), roleNames, token);
    }

    public User registerUser(String username, String email, String password) {
        String trimmedUsername = username != null ? username.trim() : null;
        String trimmedEmail = email != null ? email.trim() : null;

        if (userRepository.existsByUsernameIgnoreCase(trimmedUsername)) {
            throw EntityAlreadyExistsException.username(trimmedUsername);
        }
        if (userRepository.existsByEmailIgnoreCase(trimmedEmail)) {
            throw EntityAlreadyExistsException.email(trimmedEmail);
        }

        Role studentRole = roleRepository.findByNameIgnoreCase("STUDENT")
            .orElseThrow(() -> EntityNotFoundException.defaultRole("STUDENT"));

        User user = User.builder()
            .username(trimmedUsername)
            .email(trimmedEmail)
            .password(passwordEncoder.encode(password))
            .enabled(true)
            .roles(Set.of(studentRole))
            .build();

        return userRepository.save(user);
    }

    public User registerAdminUser(String email, String password, String roleName) {
        String trimmedEmail = email != null ? email.trim() : null;

        if (userRepository.existsByEmailIgnoreCase(trimmedEmail)) {
            throw EntityAlreadyExistsException.email(trimmedEmail);
        }

        Role role = roleRepository.findByName(roleName)
            .orElseThrow(() -> EntityNotFoundException.role(roleName));

        User user = User.builder()
            .username(trimmedEmail)
            .email(trimmedEmail)
            .password(passwordEncoder.encode(password))
            .enabled(true)
            .roles(Set.of(role))
            .build();

        return userRepository.save(user);
    }

@Transactional(readOnly = true)
    public User getUserById(UUID id) {
        return userRepository.findById(id)
            .orElseThrow(() -> UserNotFoundException.byId(id.toString()));
    }

    @Transactional(readOnly = true)
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> UserNotFoundException.byUsername(username));
    }

    @Transactional(readOnly = true)
    public java.util.List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User updateUser(UUID id, String email, boolean enabled) {
        User user = getUserById(id);
        user.setEmail(email);
        user.setEnabled(enabled);
        return userRepository.save(user);
    }

    public User changePassword(UUID userId, String oldPassword, String newPassword) {
        User user = getUserById(userId);

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("Old password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        User saved = userRepository.save(user);
        auditEventPublisher.publish(
            AuditEvent.PASSWORD_CHANGE,
            userId.toString(), user.getUsername(), null, null, null, null, true, null
        );
        return saved;
    }

    public void deleteUser(UUID id) {
        User user = getUserById(id);
        userRepository.delete(user);
    }

    public SessionCheckResponse checkSession(String username) {
        return new SessionCheckResponse(username, true);
    }

    public RefreshSessionResponse refreshSession(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> UserNotFoundException.byEmail(email));

        Set<String> roleNames = user.getRoles().stream()
            .map(Role::getName)
            .collect(Collectors.toSet());
        String newToken = jwtTokenProvider.generateToken(user.getId(), email, roleNames.stream().toList());

        return new RefreshSessionResponse(email, LocalDateTime.now().toString());
    }

    public String generateToken(User user, Set<String> roleNames) {
        return jwtTokenProvider.generateToken(user.getId(), user.getEmail(), roleNames.stream().toList());
    }

    public UserDTO mapToDTO(User user) {
        Set<String> roleNames = user.getRoles() != null
            ? user.getRoles().stream().map(Role::getName).collect(Collectors.toSet())
            : Set.of();
        return new UserDTO(user.getId(), user.getUsername(), user.getEmail(), roleNames, user.isEnabled());
    }
}
