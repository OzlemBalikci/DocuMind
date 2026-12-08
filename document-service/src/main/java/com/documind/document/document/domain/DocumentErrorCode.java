package com.documind.document.document.domain;

import com.documind.platform.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public enum DocumentErrorCode implements ErrorCode {
	UNSUPPORTED_FILE_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported file type"),
	FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "File too large");

	private final HttpStatus httpStatus;
	private final String title;

	DocumentErrorCode(HttpStatus httpStatus, String title) {
		this.httpStatus = httpStatus;
		this.title = title;
	}

	@Override
	public String code() {
		return name();
	}

	@Override
	public HttpStatus httpStatus() {
		return httpStatus;
	}

	@Override
	public String title() {
		return title;
	}
}
