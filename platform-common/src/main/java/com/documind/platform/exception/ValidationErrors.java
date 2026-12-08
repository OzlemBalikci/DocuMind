package com.documind.platform.exception;

import com.documind.platform.response.ErrorResponse;
import com.documind.platform.validation.ValidationMessages;
import jakarta.validation.ConstraintViolation;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.validation.method.ParameterErrors;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class ValidationErrors {

	private ValidationErrors() {
	}

	public static List<ErrorResponse.FieldErrorDetail> fromBindingResult(BindingResult bindingResult) {
		List<ErrorResponse.FieldErrorDetail> errors = new ArrayList<>();
		for (FieldError fieldError : bindingResult.getFieldErrors()) {
			errors.add(detail(fieldError.getField(), fieldError.getCode(), fieldError.getDefaultMessage()));
		}
		for (ObjectError globalError : bindingResult.getGlobalErrors()) {
			errors.add(detail(globalError.getObjectName(), globalError.getCode(), globalError.getDefaultMessage()));
		}
		return errors;
	}

	public static List<ErrorResponse.FieldErrorDetail> fromMethodValidation(MethodValidationResult result) {
		List<ErrorResponse.FieldErrorDetail> errors = new ArrayList<>();
		result.getParameterValidationResults().forEach(parameterResult -> {
			if (parameterResult instanceof ParameterErrors parameterErrors) {
				parameterErrors.getFieldErrors()
						.forEach(error -> errors.add(detail(error.getField(), error.getCode(), error.getDefaultMessage())));
				parameterErrors.getGlobalErrors()
						.forEach(error -> errors.add(detail(error.getObjectName(), error.getCode(), error.getDefaultMessage())));
			} else {
				MethodParameter parameter = parameterResult.getMethodParameter();
				String name = Objects.requireNonNullElse(parameter.getParameterName(), "arg" + parameter.getParameterIndex());
				parameterResult.getResolvableErrors().forEach(error -> {
					String[] codes = error.getCodes();
					String code = codes == null || codes.length == 0 ? null : codes[0];
					errors.add(detail(name, code, error.getDefaultMessage()));
				});
			}
		});
		return errors;
	}

	public static List<ErrorResponse.FieldErrorDetail> fromConstraintViolations(Set<ConstraintViolation<?>> violations) {
		List<ErrorResponse.FieldErrorDetail> errors = new ArrayList<>();
		for (ConstraintViolation<?> violation : violations) {
			String springCode = violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
			errors.add(detail(fieldName(violation), springCode, violation.getMessage()));
		}
		return errors;
	}

	public static ErrorResponse.FieldErrorDetail detail(String field, String springCode, String message) {
		return new ErrorResponse.FieldErrorDetail(field, fieldCode(springCode), message(message));
	}

	private static String fieldName(ConstraintViolation<?> violation) {
		String path = violation.getPropertyPath().toString();
		int lastDot = path.lastIndexOf('.');
		return lastDot >= 0 ? path.substring(lastDot + 1) : path;
	}

	private static String message(String defaultMessage) {
		return Objects.requireNonNullElse(defaultMessage, ValidationMessages.INVALID);
	}

	private static String fieldCode(String springCode) {
		if (springCode == null || springCode.isBlank()) {
			return "INVALID";
		}
		int dot = springCode.indexOf('.');
		String name = dot > 0 ? springCode.substring(0, dot) : springCode;
		return switch (name) {
			case "NotNull", "NotBlank", "NotEmpty" -> "REQUIRED";
			case "Email" -> "INVALID_FORMAT";
			case "Min", "DecimalMin" -> "MIN";
			case "Max", "DecimalMax" -> "MAX";
			case "Size" -> "SIZE";
			case "UNKNOWN_FIELD" -> "UNKNOWN_FIELD";
			default -> "INVALID";
		};
	}
}
