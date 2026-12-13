package com.documind.platform.exception;

public class ConflictException extends BaseException {

	public ConflictException(String detail) {
		super(CommonErrorCode.CONFLICT, detail);
	}

	public ConflictException(ErrorCode code, String detail) {
		super(code, detail);
	}
}
