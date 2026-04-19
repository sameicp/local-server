package com.sametech.models;

import java.time.LocalDate;

public record UserResponse(
        String fullName,
        String phone,
        String occupation,
        String gender,
        String address,
        String email,
        String passwordHash
) {
}
