package com.documind.platform.messaging;

import java.util.UUID;

public record UserDeletedEvent(UUID ownerId) {
}
