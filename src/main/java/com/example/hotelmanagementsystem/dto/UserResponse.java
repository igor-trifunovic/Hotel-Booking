package com.example.hotelmanagementsystem.dto;

import com.example.hotelmanagementsystem.enums.Role;
import com.example.hotelmanagementsystem.model.User;

import java.time.LocalDate;

public record UserResponse(
    Long id,
    String name,
    String email,
    LocalDate birthDate,
    Role role
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getBirthDate(),
            user.getRole()
        );
    }
}
