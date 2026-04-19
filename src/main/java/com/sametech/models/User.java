package com.sametech.models;

import java.time.LocalDate;
import java.util.Objects;

public record User(
        String fullName,
        String phone,
        LocalDate dateOfBirth,
        String occupation,
        String gender,
        String address,
        String email,
        String passwordHash
) {
    public User {
        Objects.requireNonNull(fullName, "Full name cannot be null");
        Objects.requireNonNull(phone, "Phone number cannot be null");
        Objects.requireNonNull(dateOfBirth, "Date of birth cannot be null");
        Objects.requireNonNull(occupation, "Occupation cannot be null");
        Objects.requireNonNull(gender, "Gender cannot be null");
        Objects.requireNonNull(address, "Home address cannot be null");
        Objects.requireNonNull(email, "Email cannot be null");
        Objects.requireNonNull(passwordHash, "password cannot be null");
    }
}
