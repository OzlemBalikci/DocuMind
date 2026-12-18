package com.documind.platform.context;

import org.slf4j.MDC;

public final class TraceContext {
    public static final String TRACE_ID_KEY = TraceHeaders.MDC_CORRELATION_KEY;

    private TraceContext() {

    }
    public static String currentTraceId() {
        return MDC.get(TRACE_ID_KEY);
    }
}
