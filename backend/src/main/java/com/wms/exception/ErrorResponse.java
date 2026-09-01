package com.wms.exception;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(int status, String code, String message, List<String> details, Instant timestamp) {

    public static ErrorResponse of(int status, String code, String message) {
        return new ErrorResponse(status, code, message, null, Instant.now());
    }

    public static ErrorResponse of(int status, String code, String message, List<String> details) {
        return new ErrorResponse(status, code, message, details, Instant.now());
    }
}
