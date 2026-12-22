package com.documind.platform.messaging;

import java.util.UUID;

public record DocumentUploadedEvent(UUID documentId, UUID ownerId) {
}
