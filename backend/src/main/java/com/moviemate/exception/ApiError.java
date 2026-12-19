package com.moviemate.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiError(
        int status,
        String error,
        String message,
        LocalDateTime timestamp,
        Map<String, String> fieldErrors
) {
    public static ApiError of(int status, String error, String message) {
        return new ApiError(status, error, message, LocalDateTime.now(), Map.of());
    }

    public static ApiError withFields(int status, String error, String message, Map<String, String> fieldErrors) {
        return new ApiError(status, error, message, LocalDateTime.now(), fieldErrors);
    }
}
