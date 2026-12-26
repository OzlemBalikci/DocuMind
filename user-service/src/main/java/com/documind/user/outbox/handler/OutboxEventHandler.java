package com.documind.user.outbox.handler;

import com.documind.user.model.entity.OutboxEvent;
import com.documind.user.model.enums.OutboxEventType;

public interface OutboxEventHandler {

	boolean supports(OutboxEventType type);

	void handle(OutboxEvent event);
}
