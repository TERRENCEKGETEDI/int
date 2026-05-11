package com.mrms.bl.dto;

import lombok.Data;

public class UserDto {
    @Data
    public static class ProfileUpdateRequest {
        private String firstName;
        private String lastName;
        private String currentPassword;
        private String newPassword;
    }

    @Data
    public static class UserUpdateRequest {
        private String name;
        private String email;
        private String phone;
        private String address;
        private String password;
        private String role;
    }
}