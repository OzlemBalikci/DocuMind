package com.documind.user.exception;

public class AccountDeletionPendingException extends RuntimeException {

	public AccountDeletionPendingException() {
		super(UserErrorCode.ACCOUNT_DELETION_PENDING.title());
	}

	public UserErrorCode errorCode() {
		return UserErrorCode.ACCOUNT_DELETION_PENDING;
	}
}
