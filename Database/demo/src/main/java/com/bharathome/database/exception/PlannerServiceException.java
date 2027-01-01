package com.bharathome.database.exception;

import org.springframework.http.HttpStatus;

public class PlannerServiceException extends RuntimeException {
    private final HttpStatus status;

    public PlannerServiceException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
