package com.documind.platform.exception;

import java.util.Objects;

public class ExternalServiceException extends BaseException {

	private final String serviceName;

	public ExternalServiceException(ErrorCode errorCode, String serviceName, String detail) {
		this(errorCode, serviceName, detail, null);
	}

	public ExternalServiceException(ErrorCode errorCode, String serviceName, String detail, Throwable cause) {
		super(errorCode, detail, cause);
		this.serviceName = Objects.requireNonNull(serviceName, "serviceName must not be null");
	}

	public String getServiceName() {
		return serviceName;
	}
}
