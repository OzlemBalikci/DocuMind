package com.documind.user.common;

import com.documind.platform.exception.ErrorCode;
import com.documind.platform.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class UserExceptionHandler {

	@ExceptionHandler({
			AccountDeletionPendingException.class,
			ReauthenticationRequiredException.class,
			QuotaExceededException.class
	})
	public ResponseEntity<ErrorResponse> handle(RuntimeException ex, HttpServletRequest request) {
		ErrorCode code = switch (ex) {
			case AccountDeletionPendingException pending -> pending.errorCode();
			case ReauthenticationRequiredException reauth -> reauth.errorCode();
			case QuotaExceededException quota -> quota.errorCode();
			default -> throw new IllegalStateException(ex);
		};
		return ResponseEntity.status(code.httpStatus())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(ErrorResponse.of(code, ex.getMessage(), request.getRequestURI()));
	}
}
