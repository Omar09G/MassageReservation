package com.massagereservation.backend.dto.common;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;

@Builder
public record ApiResponse<T>(
    boolean success,
    String message,
    T data,
    List<ApiErrorDetail> errors,
    LocalDateTime timestamp,
    String traceId
) {
    public static <T> ApiResponse<T> success(String message, T data, String traceId) {
        return ApiResponse.<T>builder()
            .success(true)
            .message(message)
            .data(data)
            .errors(List.of())
            .timestamp(LocalDateTime.now())
            .traceId(traceId)
            .build();
    }

    public static <T> ApiResponse<T> failure(String message, List<ApiErrorDetail> errors, String traceId) {
        return ApiResponse.<T>builder()
            .success(false)
            .message(message)
            .data(null)
            .errors(errors)
            .timestamp(LocalDateTime.now())
            .traceId(traceId)
            .build();
    }
}
