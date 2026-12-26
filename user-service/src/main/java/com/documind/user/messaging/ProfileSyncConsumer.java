package com.documind.user.messaging;

import com.documind.user.repository.UserProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
class ProfileSyncConsumer {

    private static final Logger log = LoggerFactory.getLogger(ProfileSyncConsumer.class);

    private final UserProfileRepository profiles;

    ProfileSyncConsumer(UserProfileRepository profiles) {
        this.profiles = profiles;
    }

    @RabbitListener(queues = ProfileSyncConfig.QUEUE_NAME)
    @Transactional
    public void onProfileSync(ProfileSyncEvent event) {
        UUID userId = UUID.fromString(event.userId());

        profiles.findById(userId).ifPresentOrElse(
                profile -> {
                    profile.refresh(event.email(), event.firstName(), event.lastName());
                    log.info("Profile synced from Keycloak event: userId={}, trigger={}",
                            userId, event.trigger());
                },
                () -> log.debug("Profile not found for sync, user may not have logged in yet: {}",
                        userId)
        );
    }
}
