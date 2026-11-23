package com.example.hotelbookingapp.dto;

import com.example.hotelbookingapp.enums.Role;
import com.example.hotelbookingapp.model.User;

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
