package com.documind.platform.messaging.user;

import java.time.Instant;
import java.util.UUID;

public record UserUpdatedEvent(
        UUID userId,
        String email,
        String firstName,
        String lastName,
        Instant updatedAt) {
}
