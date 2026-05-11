package com.mrms.bl.service;

import com.mrms.bl.dto.UserDto.*;
import com.mrms.bl.entity.User;
import com.mrms.bl.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public List<User> getAllUsers(String role) {
        if (role != null && !role.equals("all")) {
            // Requires adding findByRole(String role) to UserRepository
            return userRepository.findByRole(role);
        }
        return userRepository.findAll();
    }

    public User getUserById(Integer id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public User updateProfile(Integer userId, ProfileUpdateRequest request) {
        User user = getUserById(userId);

        if (request.getNewPassword() != null && !request.getNewPassword().isEmpty()) {
            if (request.getCurrentPassword() == null || !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new RuntimeException("Current password is incorrect or missing");
            }
            if (request.getNewPassword().length() < 8) {
                throw new RuntimeException("Password must be at least 8 characters long");
            }
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }

        String fullName = (request.getFirstName().trim() + " " + request.getLastName().trim()).trim();
        user.setFullName(fullName);

        return userRepository.save(user);
    }

    public User updateUser(Integer id, UserUpdateRequest request) {
        User user = getUserById(id);
        user.setFullName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhoneNumber(request.getPhone());
        user.setAddress(request.getAddress());
        user.setRole(request.getRole());

        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        return userRepository.save(user);
    }

    public void deleteUser(Integer id) {
        userRepository.deleteById(id);
    }

    public User updateStatus(Integer id, String status) {
        User user = getUserById(id);
        user.setStatus(status);
        return userRepository.save(user);
    }

    public User updateRole(Integer id, String role) {
        User user = getUserById(id);
        user.setRole(role);
        return userRepository.save(user);
    }
}