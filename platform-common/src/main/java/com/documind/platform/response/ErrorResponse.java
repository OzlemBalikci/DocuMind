package com.documind.platform.response;

import com.documind.platform.exception.ErrorCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.http.MediaType;

import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({
		"type", "title", "status", "detail", "instance",
		"code", "traceId", "timestamp", "errors"
})
public record ErrorResponse(
		URI type,
		String title,
		int status,
		String detail,
		String instance,
		String code,
		String traceId,
		Instant timestamp,
		@JsonInclude(JsonInclude.Include.NON_EMPTY) List<FieldErrorDetail> errors) {

	public static final String MEDIA_TYPE = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

	public ErrorResponse {
		if (status < 400 || status > 599) {
			throw new IllegalArgumentException("status must be 4xx or 5xx");
		}
		Objects.requireNonNull(type, "type must not be null");
		Objects.requireNonNull(title, "title must not be null");
		Objects.requireNonNull(detail, "detail must not be null");
		Objects.requireNonNull(instance, "instance must not be null");
		Objects.requireNonNull(code, "code must not be null");
		Objects.requireNonNull(timestamp, "timestamp must not be null");
		errors = errors == null ? List.of() : List.copyOf(errors);
	}

	public record FieldErrorDetail(String field, String code, String message) {
		public FieldErrorDetail {
			Objects.requireNonNull(field, "field must not be null");
			Objects.requireNonNull(code, "code must not be null");
			Objects.requireNonNull(message, "message must not be null");
		}
	}

	public static ErrorResponse of(ErrorCode errorCode, String instance) {
		return of(
				errorCode,
				errorCode.title(),
				instance,
				List.of()
		);
	}

	public static ErrorResponse of(ErrorCode errorCode, String detail, String instance) {
		return of(
				errorCode,
				detail,
				instance,
				List.of()
		);
	}

	public static ErrorResponse of(ErrorCode errorCode, String detail, String instance, List<FieldErrorDetail> errors) {
		return of(
				errorCode.httpStatus().value(),
				errorCode.code(),
				errorCode.title(),
				detail,
				instance,
				errors
		);
	}

	public static ErrorResponse of(int status, String code, String title, String detail, String instance) {
		return of(
				status,
				code,
				title,
				detail,
				instance,
				List.of()
		);
	}

	public static ErrorResponse of(int status, String code, String title, String detail, String instance, List<FieldErrorDetail> errors) {
		return new ErrorResponse(
				ErrorCode.typeOf(code),
				title,
				status,
				detail == null || detail.isBlank() ? title : detail,
				instance,
				code,
				TraceContext.currentTraceId(),
				Instant.now().truncatedTo(ChronoUnit.SECONDS),
				errors
		);
	}
}
