package com.labourfinder.user.dto;

import com.labourfinder.user.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating or updating a user. Role defaults to CUSTOMER when omitted.
 */
public record UserRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Pattern(regexp = "^[+0-9][0-9 -]{6,18}$", message = "must be a valid phone number") String phone,
        @Size(max = 80) String city,
        Role role
) {
}
