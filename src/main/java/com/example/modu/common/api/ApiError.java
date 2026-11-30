package com.example.modu.common.api;

import java.util.Map;

public record ApiError(String code, String message, String requestId, Map<String, String> details) {
    public static ApiError of(String code, String message, String requestId) {
        return new ApiError(code, message, requestId, Map.of());
    }
}
