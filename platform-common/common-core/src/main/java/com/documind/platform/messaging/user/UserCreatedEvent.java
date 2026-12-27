package com.documind.platform.messaging.user;

import java.time.Instant;
import java.util.UUID;

public record UserCreatedEvent(
        UUID userId,
        String email,
        String firstName,
        String lastName,
        Instant createdAt) {
}
