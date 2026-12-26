package com.documind.user.exception;

public class QuotaExceededException extends RuntimeException {

	public QuotaExceededException() {
		super(UserErrorCode.QUOTA_EXCEEDED.title());
	}

	public UserErrorCode errorCode() {
		return UserErrorCode.QUOTA_EXCEEDED;
	}
}
