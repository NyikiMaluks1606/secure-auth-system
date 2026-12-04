
package com.hinyikiwile.secureauthsystem.exception;

import java.time.Instant;

public class ErrorResponse {

    private final boolean success;
    private final String message;
    private final Instant timestamp;

    public ErrorResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
        this.timestamp = Instant.now();
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
