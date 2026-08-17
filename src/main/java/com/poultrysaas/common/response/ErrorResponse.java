package com.poultrysaas.common.response;

import java.time.Instant;

public record ErrorResponse(boolean success, String message, String code, Instant timestamp, String path) {

    public static ErrorResponse of(String message, String code, Instant timestamp, String path) {
        return new ErrorResponse(false, message, code, timestamp, path);
    }
}
