package com.documind.platform.context;

public final class TraceHeaders {

    private TraceHeaders(){

    }

    public static final String CORRELATION_ID = "X-Correlation-Id";
    public static final String USER_ID = "X-User-Id";
    public static final String USER_EMAIL = "X-User-Email";
    public static final String USER_ROLES = "X-User-Roles";
    public static final String MDC_TRACE_KEY = "traceId";
    @Deprecated
    public static final String MDC_CORRELATION_KEY = "correlationId";
    public static final String MDC_USER_KEY = "userId";
}
