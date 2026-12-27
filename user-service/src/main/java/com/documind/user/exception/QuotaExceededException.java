package com.documind.user.exception;

import com.documind.platform.exception.BusinessException;

public class QuotaExceededException extends BusinessException {

	public QuotaExceededException() {
		super(UserErrorCode.QUOTA_EXCEEDED);
	}
}
