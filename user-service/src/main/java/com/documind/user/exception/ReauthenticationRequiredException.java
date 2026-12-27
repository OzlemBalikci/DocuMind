package com.documind.user.exception;

import com.documind.platform.exception.BusinessException;

public class ReauthenticationRequiredException extends BusinessException {

	public ReauthenticationRequiredException() {
		super(UserErrorCode.REAUTHENTICATION_REQUIRED);
	}
}
