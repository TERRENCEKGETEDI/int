package com.mrms.bl.dto;

import lombok.Data;

// We can group related DTOs in one file for cleanliness
public class AuthDto {

    @Data
    public static class RegisterRequest {
        private String name;
        private String email;
        private String phone;
        private String address;
        private String password;
        private String role;
    }

    @Data
    public static class LoginRequest {
        private String email;
        private String password;
    }

    @Data
    public static class UserResponse {
        private Integer id;
        private String username;
        private String email;
        private String role;
        private String full_name; // Snake case to match your Node.js response exactly
        private String phone;
        private String address;
    }

    @Data
    public static class LoginResponse {
        private String token;
        private UserResponse user;
    }
}