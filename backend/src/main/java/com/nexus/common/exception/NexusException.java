package com.nexus.common.exception;

public abstract class NexusException extends RuntimeException {

    private final ErrorCode errorCode;

    protected NexusException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected NexusException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
