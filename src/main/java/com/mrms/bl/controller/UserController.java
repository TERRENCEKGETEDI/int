package com.mrms.bl.controller;

import com.mrms.bl.dto.AuthDto.RegisterRequest;
import com.mrms.bl.dto.UserDto.*;
import com.mrms.bl.entity.User;
import com.mrms.bl.service.AuthService;
import com.mrms.bl.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService; // Reusing logic from earlier for user creation

    @GetMapping
    @PreAuthorize("hasAnyAuthority('admin', 'supervisor')")
    public ResponseEntity<?> getAllUsers(@RequestParam(required = false) String role) {
        return ResponseEntity.ok(userService.getAllUsers(role));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> getUser(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> createUser(@RequestBody RegisterRequest request) {
        // Reuse the Auth service registration logic
        return ResponseEntity.status(201).body(authService.register(request));
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestAttribute("userId") Integer userId, @RequestBody ProfileUpdateRequest request) {
        try {
            return ResponseEntity.ok(userService.updateProfile(userId, request));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> updateUser(@PathVariable Integer id, @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> deleteUser(@PathVariable Integer id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> updateRole(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(userService.updateRole(id, body.get("role")));
    }

    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> deactivateUser(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.updateStatus(id, "inactive"));
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> activateUser(@PathVariable Integer id) {
        return ResponseEntity.ok(userService.updateStatus(id, "active"));
    }
}