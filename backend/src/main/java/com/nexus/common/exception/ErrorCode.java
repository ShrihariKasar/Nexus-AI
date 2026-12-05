package com.nexus.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    BAD_REQUEST(HttpStatus.BAD_REQUEST, "NX-4000"),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "NX-4001"),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "NX-4002"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "NX-4010"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "NX-4030"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "NX-4040"),
    CONFLICT(HttpStatus.CONFLICT, "NX-4090"),
    BUSINESS_RULE_VIOLATION(HttpStatus.UNPROCESSABLE_ENTITY, "NX-4220"),
    QUOTA_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "NX-4290"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "NX-5000"),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "NX-5030");

    private final HttpStatus httpStatus;
    private final String code;

    ErrorCode(HttpStatus httpStatus, String code) {
        this.httpStatus = httpStatus;
        this.code = code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getCode() {
        return code;
    }
}
