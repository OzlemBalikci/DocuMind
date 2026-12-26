package com.documind.document.document.domain;

import com.documind.platform.exception.ErrorCode;

public enum DocumentErrorCode implements ErrorCode {
	UNSUPPORTED_FILE_TYPE(415, "Unsupported file type"),
	FILE_TOO_LARGE(413, "File too large");

	private final int httpStatus;
	private final String title;

	DocumentErrorCode(int httpStatus, String title) {
		this.httpStatus = httpStatus;
		this.title = title;
	}

	@Override
	public String code() {
		return name();
	}

	@Override
	public int httpStatus() {
		return httpStatus;
	}

	@Override
	public String title() {
		return title;
	}
}
