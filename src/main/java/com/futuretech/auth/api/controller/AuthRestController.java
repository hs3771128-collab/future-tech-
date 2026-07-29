package com.futuretech.auth.api.controller;

import com.futuretech.shared.api.ApiResponse;
import com.futuretech.auth.api.dto.UserDTO;
import com.futuretech.auth.api.dto.RegisterRequest;
import com.futuretech.auth.api.dto.UserUpdateRequest;
import com.futuretech.auth.api.dto.RoleDTO;
import com.futuretech.auth.api.dto.LoginRequest;
import com.futuretech.auth.api.dto.LoginResponse;
import com.futuretech.auth.application.AuthService;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.infrastructure.config.JwtTokenProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;

    public AuthRestController(AuthService authService, JwtTokenProvider jwtTokenProvider,
                          UserRepository userRepository) {
        this.authService = authService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
    }

    @GetMapping("/session-check")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sessionCheck(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Session expired"));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("username", authentication.getName());
        data.put("authenticated", true);
        return ResponseEntity.ok(ApiResponse.success("Session active", data));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<Map<String, Object>>> refreshSession(
            Authentication authentication, HttpServletResponse response) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Session expired"));
        }

        String email = authentication.getName();
        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            Set<String> roleNames = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
            String newToken = jwtTokenProvider.generateToken(user.getId(), email, roleNames.stream().toList());
            Cookie jwtCookie = new Cookie("jwt_token", newToken);
            jwtCookie.setPath("/");
            jwtCookie.setHttpOnly(true);
            jwtCookie.setMaxAge(86400);
            response.addCookie(jwtCookie);
        });

        Map<String, Object> data = new HashMap<>();
        data.put("username", email);
        data.put("refreshedAt", LocalDateTime.now().toString());
        return ResponseEntity.ok(ApiResponse.success("Session extended successfully", data));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserDTO>> registerUser(@Valid @RequestBody RegisterRequest request) {
        User user = authService.registerUser(
            request.username(),
            request.email(),
            request.password()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<UserDTO>success("User registered successfully", mapToDTO(user)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        User user = authService.login(request.email(), request.password());
        Set<String> roleNames = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), roleNames.stream().toList());

        Cookie jwtCookie = new Cookie("jwt_token", token);
        jwtCookie.setPath("/");
        jwtCookie.setHttpOnly(true);
        jwtCookie.setMaxAge((int) (86400000 / 1000));
        response.addCookie(jwtCookie);

        LoginResponse loginResponse = new LoginResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            roleNames,
            token
        );
        return ResponseEntity.ok(ApiResponse.<LoginResponse>success("Login successful", loginResponse));
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user:read')")
    public ResponseEntity<ApiResponse<UserDTO>> getUserById(@PathVariable UUID id) {
        User user = authService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.<UserDTO>success("User retrieved successfully", mapToDTO(user)));
    }

    @GetMapping("/users/username/{username}")
    @PreAuthorize("hasAuthority('user:read')")
    public ResponseEntity<ApiResponse<UserDTO>> getUserByUsername(@PathVariable String username) {
        User user = authService.getUserByUsername(username);
        return ResponseEntity.ok(ApiResponse.<UserDTO>success("User retrieved successfully", mapToDTO(user)));
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('user:read')")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getAllUsers() {
        List<User> users = authService.getAllUsers();
        List<UserDTO> dtos = users.stream().map(this::mapToDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<UserDTO>>success("Users retrieved successfully", dtos));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<ApiResponse<UserDTO>> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UserUpdateRequest request) {
        User userDetails = new User();
        userDetails.setEmail(request.email());
        userDetails.setEnabled(request.enabled());
        User user = authService.updateUser(id, userDetails);
        return ResponseEntity.ok(ApiResponse.<UserDTO>success("User updated successfully", mapToDTO(user)));
    }

    @PostMapping("/users/{id}/change-password")
    @PreAuthorize("hasAuthority('user:write') or hasAuthority('profile:write')")
    public ResponseEntity<ApiResponse<UserDTO>> changePassword(
            @PathVariable UUID id,
            @RequestParam String oldPassword,
            @RequestParam String newPassword) {
        User user = authService.changePassword(id, oldPassword, newPassword);
        return ResponseEntity.ok(ApiResponse.<UserDTO>success("Password changed successfully", mapToDTO(user)));
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable UUID id) {
        authService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.<Void>success("User deleted successfully", null));
    }

    @PostMapping("/admin/users")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<ApiResponse<UserDTO>> createAdminUser(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String role) {
        User user = authService.registerAdminUser(email, password, role.toUpperCase());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<UserDTO>success("User created successfully with role: " + role, mapToDTO(user)));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<ApiResponse<RoleDTO>> createRole(@RequestParam String name) {
        Role role = authService.createRole(name);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<RoleDTO>success("Role created successfully", mapToRoleDTO(role)));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('user:write')")
    public ResponseEntity<ApiResponse<List<RoleDTO>>> getAllRoles() {
        List<Role> roles = authService.getAllRoles();
        List<RoleDTO> dtos = roles.stream().map(this::mapToRoleDTO).toList();
        return ResponseEntity.ok(ApiResponse.success("Roles retrieved successfully", dtos));
    }

    private UserDTO mapToDTO(User user) {
        Set<String> roleNames = user.getRoles() != null
            ? user.getRoles().stream().map(Role::getName).collect(Collectors.toSet())
            : Set.of();

        return new UserDTO(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            roleNames,
            user.isEnabled()
        );
    }

    private RoleDTO mapToRoleDTO(Role role) {
        return new RoleDTO(role.getId(), role.getName());
    }
}
