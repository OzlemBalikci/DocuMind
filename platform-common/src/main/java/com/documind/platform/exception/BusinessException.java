package com.documind.platform.exception;

public class BusinessException extends PlatformException{
    public BusinessException(ErrorCode code) {
        super(code, null);
    }

    public BusinessException(ErrorCode code, String detail) {
        super(code, detail);
    }
}
