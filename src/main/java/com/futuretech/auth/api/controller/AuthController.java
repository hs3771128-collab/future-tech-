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
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserDTO>> registerUser(@Valid @RequestBody RegisterRequest request) {
        User user = authService.registerUser(
            request.username(),
            request.email(),
            request.password(),
            request.roles()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<UserDTO>success("User registered successfully", mapToDTO(user)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        User user = authService.login(request.email(), request.password());
        LoginResponse response = new LoginResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getRoles().stream().map(Role::getName).collect(java.util.stream.Collectors.toSet())
        );
        return ResponseEntity.ok(ApiResponse.<LoginResponse>success("Login successful", response));
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<UserDTO>> getUserById(@PathVariable UUID id) {
        User user = authService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.<UserDTO>success("User retrieved successfully", mapToDTO(user)));
    }

    @GetMapping("/users/username/{username}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<UserDTO>> getUserByUsername(@PathVariable String username) {
        User user = authService.getUserByUsername(username);
        return ResponseEntity.ok(ApiResponse.<UserDTO>success("User retrieved successfully", mapToDTO(user)));
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getAllUsers() {
        List<User> users = authService.getAllUsers();
        List<UserDTO> dtos = users.stream().map(this::mapToDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.<List<UserDTO>>success("Users retrieved successfully", dtos));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")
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
    @PreAuthorize("hasRole('ADMIN') or hasRole('STAFF') or hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<UserDTO>> changePassword(
            @PathVariable UUID id,
            @RequestParam String oldPassword,
            @RequestParam String newPassword) {
        User user = authService.changePassword(id, oldPassword, newPassword);
        return ResponseEntity.ok(ApiResponse.<UserDTO>success("Password changed successfully", mapToDTO(user)));
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable UUID id) {
        authService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.<Void>success("User deleted successfully", null));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RoleDTO>> createRole(@RequestParam String name) {
        Role role = authService.createRole(name);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<RoleDTO>success("Role created successfully", mapToRoleDTO(role)));
    }

    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<RoleDTO>>> getAllRoles() {
        List<Role> roles = authService.getAllRoles();
        List<RoleDTO> dtos = roles.stream().map(this::mapToRoleDTO).collect(Collectors.toList());
        return ResponseEntity.ok((ApiResponse<List<RoleDTO>>) ApiResponse.success(dtos));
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
