package com.documind.document.document.domain;

import com.documind.platform.exception.ErrorCode;
import com.documind.platform.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class DocumentExceptionHandler {

	@ExceptionHandler(InvalidDocumentFileException.class)
	public ResponseEntity<ErrorResponse> handleInvalid(InvalidDocumentFileException ex, HttpServletRequest request) {
		return problem(ex.errorCode(), ex.getMessage(), request);
	}

	@ExceptionHandler(UnsupportedFileTypeException.class)
	public ResponseEntity<ErrorResponse> handleUnsupported(UnsupportedFileTypeException ex,
			HttpServletRequest request) {
		return problem(ex.errorCode(), ex.getMessage(), request);
	}

	@ExceptionHandler(FileTooLargeException.class)
	public ResponseEntity<ErrorResponse> handleTooLarge(FileTooLargeException ex, HttpServletRequest request) {
		return problem(ex.errorCode(), ex.getMessage(), request);
	}

	private static ResponseEntity<ErrorResponse> problem(ErrorCode code, String detail, HttpServletRequest request) {
		return ResponseEntity.status(code.httpStatus())
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(ErrorResponse.of(code, detail, request.getRequestURI()));
	}
}
