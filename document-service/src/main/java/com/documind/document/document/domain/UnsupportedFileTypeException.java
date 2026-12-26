package com.documind.document.document.domain;

import com.documind.platform.exception.ErrorCode;

public class UnsupportedFileTypeException extends RuntimeException {

	public UnsupportedFileTypeException() {
		super(DocumentErrorCode.UNSUPPORTED_FILE_TYPE.title());
	}

	public ErrorCode errorCode() {
		return DocumentErrorCode.UNSUPPORTED_FILE_TYPE;
	}
}
