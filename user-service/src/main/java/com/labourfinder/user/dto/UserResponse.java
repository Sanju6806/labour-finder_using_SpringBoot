package com.labourfinder.user.dto;

import com.labourfinder.user.entity.Role;
import com.labourfinder.user.entity.User;

import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String city,
        Role role,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getCity(), user.getRole(), user.getCreatedAt(), user.getUpdatedAt());
    }
}
