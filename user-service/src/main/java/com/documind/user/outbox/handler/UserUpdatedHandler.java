package com.documind.user.outbox.handler;

import com.documind.platform.messaging.user.UserEventConstants;
import com.documind.user.domain.entity.OutboxEvent;
import com.documind.user.domain.enums.OutboxEventType;
import com.documind.user.messaging.publisher.UserEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserUpdatedHandler implements OutboxEventHandler {

	private final UserEventPublisher publisher;

	@Override
	public boolean supports(OutboxEventType type) {
		return type == OutboxEventType.USER_UPDATED;
	}

	@Override
	public void handle(OutboxEvent event) {
		publisher.publish(event.getId(), UserEventConstants.ROUTING_KEY_UPDATED, event.getPayload());
	}
}
