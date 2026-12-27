package com.documind.document.messaging;

import com.documind.platform.messaging.document.DocumentQueues;
import com.documind.platform.messaging.document.DocumentUploadedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@RequiredArgsConstructor
public class DocumentEventPublisher {

	private final RabbitTemplate rabbitTemplate;
	private final ObjectMapper objectMapper;

	public void publishUploaded(UUID documentId, UUID ownerId) {
		try {
			String body = objectMapper.writeValueAsString(new DocumentUploadedEvent(documentId, ownerId));
			rabbitTemplate.convertAndSend(DocumentQueues.DOCUMENT_UPLOADED, body);
		} catch (JacksonException ex) {
			throw new IllegalStateException("Could not publish document.uploaded", ex);
		}
	}
}
