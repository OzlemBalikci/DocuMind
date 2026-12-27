package com.documind.platform.messaging.user;

public final class UserEventConstants {

    public static final String EXCHANGE = "documind.user.events";
    public static final String ROUTING_KEY_CREATED = "user.created";
    public static final String ROUTING_KEY_UPDATED = "user.updated";
    public static final String ROUTING_KEY_DELETED = "user.deleted";

    private UserEventConstants() {
    }
}
