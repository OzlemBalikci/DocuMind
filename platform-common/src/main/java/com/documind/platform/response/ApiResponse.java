package com.documind.platform.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"status" ,"message", "data" , "meta"})
public record ApiResponse<T>(ResponseStatus status, String message, T data, ResponseMeta meta) {

    public static final String DEFAULT_MESSAGE = "Success";

    public ApiResponse {
        if (status != ResponseStatus.SUCCESS) {
            throw new IllegalArgumentException("ApiResponse is just for successful responses.");
        }
        Objects.requireNonNull(message, "message must not be null");
        Objects.requireNonNull(meta, "meta must not be null");
    }

    public static <T> ApiResponse<T> ok(T data) {
        return ok(data, DEFAULT_MESSAGE);
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(ResponseStatus.SUCCESS, message, data, ResponseMeta.now());
    }

    public static <T> ApiResponse<List<T>> page(PageResponse<T> result) {
        return page(result, DEFAULT_MESSAGE);
    }

    public static <T> ApiResponse<List<T>> page(PageResponse<T> result, String message) {
        return new ApiResponse<>(ResponseStatus.SUCCESS, message,
                result.items(), ResponseMeta.now(result.pagination()));
    }
}

