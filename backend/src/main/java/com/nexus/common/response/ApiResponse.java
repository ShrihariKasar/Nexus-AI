package com.nexus.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.nexus.common.util.CorrelationIdUtil;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        ApiError error,
        Instant timestamp,
        String correlationId
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(
                true,
                data,
                null,
                Instant.now(),
                CorrelationIdUtil.currentOrNone()
        );
    }

    public static ApiResponse<Void> ok() {
        return ok(null);
    }

    public static ApiResponse<Void> fail(ApiError error) {
        return new ApiResponse<>(
                false,
                null,
                error,
                Instant.now(),
                CorrelationIdUtil.currentOrNone()
        );
    }
}
