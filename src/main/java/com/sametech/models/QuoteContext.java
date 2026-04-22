package com.sametech.models;

import java.time.LocalDateTime;

public record QuoteContext(
        String fullName,
        String occupation,
        String gender,
        LocalDateTime timestamp
) {
}
