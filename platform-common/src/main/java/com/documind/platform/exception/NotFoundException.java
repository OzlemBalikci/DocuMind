package com.documind.platform.exception;

import java.util.Objects;

public class NotFoundException extends PlatformException {
	public NotFoundException(String resource, Object id) {
		super(CommonErrorCode.NOT_FOUND, resource + " not found: " + id);
	}
	public NotFoundException(ErrorCode code, String detail) { super(code, detail); }
}

