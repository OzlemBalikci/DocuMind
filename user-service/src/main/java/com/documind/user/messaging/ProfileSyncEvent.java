package com.documind.user.messaging;

public record ProfileSyncEvent(
        String userId,
        String email,
        String firstName,
        String lastName,
        String trigger) {
}
