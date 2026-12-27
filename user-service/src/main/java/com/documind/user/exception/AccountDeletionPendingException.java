package com.documind.user.exception;

import com.documind.platform.exception.BusinessException;

public class AccountDeletionPendingException extends BusinessException {

	public AccountDeletionPendingException() {
		super(UserErrorCode.ACCOUNT_DELETION_PENDING);
	}
}
