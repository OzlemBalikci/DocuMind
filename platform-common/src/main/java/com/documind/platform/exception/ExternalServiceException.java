package com.documind.platform.exception;

public class ExternalServiceException extends BaseException {
    public ExternalServiceException(ErrorCode code, String service, Throwable cause) {
        super(code, service + "call failed", cause);
    }
}
