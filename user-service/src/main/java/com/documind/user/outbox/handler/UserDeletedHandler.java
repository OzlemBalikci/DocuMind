package com.documind.user.outbox.handler;

import com.documind.platform.messaging.user.UserEventConstants;
import com.documind.user.domain.entity.OutboxEvent;
import com.documind.user.domain.enums.OutboxEventType;
import com.documind.user.messaging.publisher.UserEventPublisher;
import com.documind.user.service.DeletionSteps;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserDeletedHandler implements OutboxEventHandler {

	private final DeletionSteps deletionSteps;
	private final UserEventPublisher publisher;

	@Override
	public boolean supports(OutboxEventType type) {
		return type == OutboxEventType.USER_DELETED;
	}

	@Override
	public void handle(OutboxEvent event) {
		deletionSteps.execute(event.getAggregateId());
		publisher.publish(event.getId(), UserEventConstants.ROUTING_KEY_DELETED, event.getPayload());
	}
}
