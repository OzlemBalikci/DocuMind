package com.documind.user.common;

public class QuotaExceededException extends RuntimeException {

	public QuotaExceededException() {
		super(UserErrorCode.QUOTA_EXCEEDED.title());
	}

	public UserErrorCode errorCode() {
		return UserErrorCode.QUOTA_EXCEEDED;
	}
}
