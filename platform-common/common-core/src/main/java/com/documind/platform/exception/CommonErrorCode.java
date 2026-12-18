package com.documind.platform.exception;

public enum CommonErrorCode implements ErrorCode {
    VALIDATION_ERROR(400, "Validation failed"),
    MALFORMED_REQUEST(400, "Malformed request body"),
    PAYLOAD_TOO_LARGE(413, "Payload too large"),
    PRECONDITION_FAILED(412, "Precondition failed"),
    MISSING_PARAMETER(400, "Missing or invalid parameter"),
    UNAUTHORIZED(401, "Unauthorized"),
    FORBIDDEN(403, "Forbidden"),
    NOT_FOUND(404, "Resource not found"),
    METHOD_NOT_ALLOWED(405, "Method not allowed"),
    NOT_ACCEPTABLE(406, "Not acceptable"),
    CONFLICT(409, "Conflict"),
    CONCURRENT_MODIFICATION(409, "Concurrent modification"),
    UNSUPPORTED_MEDIA_TYPE(415, "Unsupported media type"),
    TOO_MANY_REQUESTS(429, "Too many requests"),
    INTERNAL_ERROR(500, "Internal server error"),
    BAD_GATEWAY(502, "Bad gateway"),
    SERVICE_UNAVAILABLE(503, "Service unavailable"),
    GATEWAY_TIMEOUT(504, "Gateway timeout");

    private final int httpStatus;
    private final String title;

    CommonErrorCode(int httpStatus, String title) {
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
