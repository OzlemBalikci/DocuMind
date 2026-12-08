package com.documind.user.common;

import com.documind.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum UserErrorCode implements ErrorCode {
	REAUTHENTICATION_REQUIRED(HttpStatus.FORBIDDEN, "Please sign in again to continue"),
	ACCOUNT_DELETION_PENDING(HttpStatus.CONFLICT, "This account is being deleted"),
	QUOTA_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "Usage quota exceeded, please try again later");

	private final HttpStatus httpStatus;
	private final String title;

	UserErrorCode(HttpStatus httpStatus, String title) {
		this.httpStatus = httpStatus;
		this.title = title;
	}

	@Override
	public String code() {
		return name();
	}

	@Override
	public HttpStatus httpStatus() {
		return httpStatus;
	}

	@Override
	public String title() {
		return title;
	}
}
