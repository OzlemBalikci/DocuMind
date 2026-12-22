package com.documind.platform.web;

import com.documind.platform.exception.*;
import com.documind.platform.api.ErrorResponse;
import com.documind.platform.validation.ValidationMessages;
import com.documind.platform.web.ValidationErrors;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.method.MethodValidationException;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final String RETRY_AFTER_SECONDS = "1";

	@ExceptionHandler(BaseException.class)
	public ResponseEntity<Object> handlePlatform(BaseException ex, HttpServletRequest request) {
		ErrorCode code = ex.getErrorCode();
		if (code.httpStatus() >= 500) {
			log.error("API error {} on {} {}", code.code(), request.getMethod(), request.getRequestURI(), ex);
		} else {
			log.warn("{} at {}: {}", code.code(), request.getRequestURI(), ex.getMessage());
		}
		return respond(ErrorResponse.of(code, ex.getMessage(), request.getRequestURI()), new HttpHeaders());
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
		return respond(ErrorResponse.of(
				CommonErrorCode.VALIDATION_ERROR,
				CommonErrorCode.VALIDATION_ERROR.title(),
				request.getRequestURI(),
				ValidationErrors.fromConstraintViolations(ex.getConstraintViolations())), new HttpHeaders());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
		log.warn("Data integrity violation on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return respond(ErrorResponse.of(CommonErrorCode.CONFLICT, request.getRequestURI()), new HttpHeaders());
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	public ResponseEntity<Object> handleOptimisticLock(OptimisticLockingFailureException ex, HttpServletRequest request) {
		log.warn("Optimistic lock failure on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return respond(ErrorResponse.of(CommonErrorCode.CONCURRENT_MODIFICATION, request.getRequestURI()), new HttpHeaders());
	}

	@ExceptionHandler(PessimisticLockingFailureException.class)
	public ResponseEntity<Object> handlePessimisticLock(PessimisticLockingFailureException ex, HttpServletRequest request) {
		log.warn("Pessimistic lock failure on {} {}", request.getMethod(), request.getRequestURI(), ex);
		HttpHeaders headers = new HttpHeaders();
		headers.set(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS);
		return respond(ErrorResponse.of(CommonErrorCode.SERVICE_UNAVAILABLE, request.getRequestURI()), headers);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		boolean anonymous = auth == null || auth instanceof AnonymousAuthenticationToken;
		ErrorCode code = anonymous ? CommonErrorCode.UNAUTHORIZED : CommonErrorCode.FORBIDDEN;
		return respond(ErrorResponse.of(code, request.getRequestURI()), new HttpHeaders());
	}

	@ExceptionHandler(MultipartException.class)
	public ResponseEntity<Object> handleMultipart(MultipartException ex, HttpServletRequest request) {
		return respond(ErrorResponse.of(CommonErrorCode.MALFORMED_REQUEST, request.getRequestURI()), new HttpHeaders());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Object> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
		return respond(ErrorResponse.of(CommonErrorCode.INTERNAL_ERROR, request.getRequestURI()), new HttpHeaders());
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
			MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return respond(ErrorResponse.of(
				CommonErrorCode.VALIDATION_ERROR,
				CommonErrorCode.VALIDATION_ERROR.title(),
				path(request),
				ValidationErrors.fromBindingResult(ex.getBindingResult())), headers);
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(
			HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return validation(ex, headers, request);
	}

	@Override
	protected ResponseEntity<Object> handleMethodValidationException(
			MethodValidationException ex, HttpHeaders headers, HttpStatus status, WebRequest request) {
		return validation(ex, headers, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(
			HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		UnrecognizedPropertyException unrecognized = JacksonUnreadableCause.unrecognizedProperty(ex);
		if (unrecognized != null) {
			return respond(ErrorResponse.of(
					CommonErrorCode.VALIDATION_ERROR,
					CommonErrorCode.VALIDATION_ERROR.title(),
					path(request),
					List.of(ValidationErrors.detail(
							unrecognized.getPropertyName(), "UNKNOWN_FIELD", ValidationMessages.UNKNOWN_FIELD))),
					headers);
		}
		return respond(ErrorResponse.of(
				CommonErrorCode.MALFORMED_REQUEST,
				"Request body is missing or unreadable",
				path(request)), headers);
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestParameter(
			MissingServletRequestParameterException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return respond(ErrorResponse.of(
				CommonErrorCode.MISSING_PARAMETER,
				"Required parameter '" + ex.getParameterName() + "' is missing",
				path(request)), headers);
	}

	@Override
	protected ResponseEntity<Object> handleMissingServletRequestPart(
			MissingServletRequestPartException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return respond(ErrorResponse.of(
				CommonErrorCode.MALFORMED_REQUEST,
				"Required request part '" + ex.getRequestPartName() + "' is missing",
				path(request)), headers);
	}

	@Override
	protected ResponseEntity<Object> handleServletRequestBindingException(
			ServletRequestBindingException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		if (ex instanceof MissingRequestHeaderException missing) {
			return respond(ErrorResponse.of(
					CommonErrorCode.MISSING_PARAMETER,
					"Required header '" + missing.getHeaderName() + "' is missing",
					path(request)), headers);
		}
		return super.handleServletRequestBindingException(ex, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(
			TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String name = ex instanceof MethodArgumentTypeMismatchException mismatch
				? mismatch.getName()
				: ex.getPropertyName();
		if (name == null || name.isBlank()) {
			name = "value";
		}
		return respond(ErrorResponse.of(
				CommonErrorCode.MISSING_PARAMETER,
				"Parameter '" + name + "' has an invalid value",
				path(request)), headers);
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
			MaxUploadSizeExceededException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return respond(ErrorResponse.of(CommonErrorCode.PAYLOAD_TOO_LARGE, path(request)), headers);
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(
			Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		String detail = null;
		if (!status.is5xxServerError() && body instanceof ProblemDetail problem && problem.getDetail() != null) {
			detail = problem.getDetail();
		}
		ErrorCode code = codeFor(status.value());
		ErrorResponse response;
		if (code != null) {
			response = ErrorResponse.of(code, detail, path(request));
		} else if (status.value() >= 400 && status.value() <= 599) {
			String safeDetail = detail == null || detail.isBlank() ? "HTTP " + status.value() : detail;
			response = ErrorResponse.of(status.value(), "HTTP_" + status.value(), safeDetail, safeDetail, path(request));
		} else {
			response = ErrorResponse.of(CommonErrorCode.INTERNAL_ERROR, path(request));
		}
		if (status.is5xxServerError()) {
			log.error("Server error at {}", path(request), ex);
		}
		return respond(response, headers);
	}

	private static ResponseEntity<Object> validation(
			MethodValidationResult result, HttpHeaders headers, WebRequest request) {
		return respond(ErrorResponse.of(
				CommonErrorCode.VALIDATION_ERROR,
				CommonErrorCode.VALIDATION_ERROR.title(),
				path(request),
				ValidationErrors.fromMethodValidation(result)), headers);
	}

	private static ErrorCode codeFor(int status) {
		return switch (status) {
			case 400 -> CommonErrorCode.MALFORMED_REQUEST;
			case 401 -> CommonErrorCode.UNAUTHORIZED;
			case 403 -> CommonErrorCode.FORBIDDEN;
			case 404 -> CommonErrorCode.NOT_FOUND;
			case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
			case 406 -> CommonErrorCode.NOT_ACCEPTABLE;
			case 409 -> CommonErrorCode.CONFLICT;
			case 412 -> CommonErrorCode.PRECONDITION_FAILED;
			case 413 -> CommonErrorCode.PAYLOAD_TOO_LARGE;
			case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
			case 429 -> CommonErrorCode.TOO_MANY_REQUESTS;
			case 500 -> CommonErrorCode.INTERNAL_ERROR;
			case 502 -> CommonErrorCode.BAD_GATEWAY;
			case 503 -> CommonErrorCode.SERVICE_UNAVAILABLE;
			case 504 -> CommonErrorCode.GATEWAY_TIMEOUT;
			default -> null;
		};
	}

	private static ResponseEntity<Object> respond(ErrorResponse body, HttpHeaders headers) {
		return ResponseEntity.status(body.status())
				.headers(headers)
				.contentType(MediaType.APPLICATION_PROBLEM_JSON)
				.body(body);
	}

	private static String path(WebRequest request) {
		return request instanceof ServletWebRequest servletRequest
				? servletRequest.getRequest().getRequestURI()
				: "unknown";
	}
}
