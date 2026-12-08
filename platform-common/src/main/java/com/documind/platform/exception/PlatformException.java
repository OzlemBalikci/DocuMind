package com.documind.platform.exception;

import java.util.Objects;

public abstract class PlatformException extends RuntimeException {

    private final ErrorCode errorCode;

    protected PlatformException(ErrorCode errorCode, String detail) {
        this(errorCode, detail, null);
    }

    protected PlatformException(ErrorCode errorCode, String detail, Throwable cause) {
        super(detail == null || detail.isBlank() ? errorCode.title() : detail, cause);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

}
