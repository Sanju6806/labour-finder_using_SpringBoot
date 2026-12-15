package com.labourfinder.labour.client;

/** Subset of user-service's UserResponse. */
public record UserAccount(Long id, String fullName, String email, String phone, String city, String role) {
}
