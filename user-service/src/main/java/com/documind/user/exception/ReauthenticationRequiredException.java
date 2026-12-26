package com.documind.user.exception;

public class ReauthenticationRequiredException extends RuntimeException {

	public ReauthenticationRequiredException() {
		super(UserErrorCode.REAUTHENTICATION_REQUIRED.title());
	}

	public UserErrorCode errorCode() {
		return UserErrorCode.REAUTHENTICATION_REQUIRED;
	}
}
