package com.documind.user.messaging.consumer;

import com.documind.user.config.RabbitMQConfig;
import com.documind.user.messaging.event.ProfileSyncEvent;
import com.documind.user.service.IProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProfileSyncConsumer {

    private final IProfileService profileService;

    @RabbitListener(queues = RabbitMQConfig.PROFILE_SYNC_QUEUE)
    public void onProfileSync(ProfileSyncEvent event) {
        log.info("Keycloak event received: userId={}, type={}", event.userId(), event.eventType());
        try {
            UUID userId = UUID.fromString(event.userId());
            switch (event.eventType()) {
                case "REGISTER", "UPDATE_PROFILE" -> profileService.syncFromKeycloak(
                        userId, event.email(), event.firstName(), event.lastName());
                case "DELETE" -> profileService.deleteByKeycloakId(userId);
                default -> log.warn("Unknown Keycloak event type skipped: {}", event.eventType());
            }
        } catch (IllegalArgumentException ex) {
            log.error("Invalid event data, sending to DLQ: {}", event, ex);
            throw new AmqpRejectAndDontRequeueException("Invalid event data", ex);
        } catch (Exception ex) {
            log.error("Failed to process Keycloak event: userId={}, type={}", event.userId(), event.eventType(), ex);
            throw new AmqpRejectAndDontRequeueException("Processing failed", ex);
        }
    }
}
