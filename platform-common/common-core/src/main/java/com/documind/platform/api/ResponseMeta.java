package com.documind.platform.api;

import com.documind.platform.context.TraceContext;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponseMeta(
        String traceId,
        Instant timestamp,
        PageMeta pagination) {

    public static ResponseMeta now() {
        return new ResponseMeta(
                TraceContext.currentTraceId(),
                Instant.now(), null
        );
    }

    public static ResponseMeta now(PageMeta pagination) {
        return new ResponseMeta(
                TraceContext.currentTraceId(),
                Instant.now(), pagination
        );
    }
}
