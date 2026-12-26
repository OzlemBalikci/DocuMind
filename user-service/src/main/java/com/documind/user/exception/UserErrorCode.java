package com.documind.user.exception;

import com.documind.platform.exception.ErrorCode;

public enum UserErrorCode implements ErrorCode {
	REAUTHENTICATION_REQUIRED(403, "Please sign in again to continue"),
	ACCOUNT_DELETION_PENDING(409, "This account is being deleted"),
	QUOTA_EXCEEDED(429, "Usage quota exceeded, please try again later");

	private final int httpStatus;
	private final String title;

	UserErrorCode(int httpStatus, String title) {
		this.httpStatus = httpStatus;
		this.title = title;
	}

	@Override
	public String code() {
		return name();
	}

	@Override
	public int httpStatus() {
		return httpStatus;
	}

	@Override
	public String title() {
		return title;
	}
}
