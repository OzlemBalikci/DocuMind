package com.documind.user.outbox.handler;

import com.documind.user.domain.entity.OutboxEvent;
import com.documind.user.domain.enums.OutboxEventType;

public interface OutboxEventHandler {

	boolean supports(OutboxEventType type);

	void handle(OutboxEvent event);
}
