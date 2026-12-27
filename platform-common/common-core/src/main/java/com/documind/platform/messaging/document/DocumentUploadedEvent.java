package com.documind.platform.messaging.document;

import java.util.UUID;

public record DocumentUploadedEvent(UUID documentId, UUID ownerId) {
}
