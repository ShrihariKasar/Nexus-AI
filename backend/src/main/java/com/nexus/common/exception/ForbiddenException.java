package com.nexus.common.exception;

public class ForbiddenException extends NexusException {

    public ForbiddenException(String message) {
        super(ErrorCode.FORBIDDEN, message);
    }
}
