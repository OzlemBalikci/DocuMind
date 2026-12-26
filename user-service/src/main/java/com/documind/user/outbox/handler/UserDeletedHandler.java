package com.documind.user.outbox.handler;

import com.documind.user.service.DeletionSteps;
import com.documind.user.model.entity.OutboxEvent;
import com.documind.user.model.enums.OutboxEventType;
import org.springframework.stereotype.Component;

@Component
public class UserDeletedHandler implements OutboxEventHandler {

	private final DeletionSteps deletionSteps;

	public UserDeletedHandler(DeletionSteps deletionSteps) {
		this.deletionSteps = deletionSteps;
	}

	@Override
	public boolean supports(OutboxEventType type) {
		return type == OutboxEventType.USER_DELETED;
	}

	@Override
	public void handle(OutboxEvent event) {
		deletionSteps.execute(event.getAggregateId());
	}
}
