package com.documind.user.messaging.publisher;

import com.documind.platform.messaging.user.UserEventConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

	private final RabbitTemplate rabbitTemplate;

	public void publish(UUID eventId, String routingKey, String jsonPayload) {
		Message message = MessageBuilder
				.withBody(jsonPayload.getBytes(StandardCharsets.UTF_8))
				.setContentType(MessageProperties.CONTENT_TYPE_JSON)
				.setMessageId(eventId.toString())
				.build();

		CorrelationData correlationData = new CorrelationData(eventId.toString());

		rabbitTemplate.send(
				UserEventConstants.EXCHANGE,
				routingKey,
				message,
				correlationData);

		try {
			CorrelationData.Confirm confirm = correlationData.getFuture().get(5, TimeUnit.SECONDS);
			if (!confirm.isAck()) {
				throw new IllegalStateException("RabbitMQ NACK for event " + eventId + ": " + confirm.getReason());
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted waiting for publisher confirm: " + eventId, e);
		} catch (Exception e) {
			throw new IllegalStateException("Publisher confirm failed for event " + eventId, e);
		}

		log.debug("Event published: id={}, routingKey={}", eventId, routingKey);
	}
}
