package com.documind.document.document.domain;

import com.documind.platform.exception.ErrorCode;

public class FileTooLargeException extends RuntimeException {

	public FileTooLargeException() {
		super(DocumentErrorCode.FILE_TOO_LARGE.title());
	}

	public ErrorCode errorCode() {
		return DocumentErrorCode.FILE_TOO_LARGE;
	}
}
