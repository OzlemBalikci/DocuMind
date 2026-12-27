package com.documind.user.messaging.event;

public record ProfileSyncEvent(
        String userId,
        String email,
        String firstName,
        String lastName,
        String eventType) {
}
