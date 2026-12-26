package com.documind.document.document.domain;

import com.documind.platform.exception.CommonErrorCode;
import com.documind.platform.exception.ErrorCode;

public class InvalidDocumentFileException extends RuntimeException {

	public InvalidDocumentFileException(String message) {
		super(message);
	}

	public ErrorCode errorCode() {
		return CommonErrorCode.VALIDATION_ERROR;
	}
}
