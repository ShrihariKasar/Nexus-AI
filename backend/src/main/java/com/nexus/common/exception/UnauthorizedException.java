package com.nexus.common.exception;

public class UnauthorizedException extends NexusException {

    public UnauthorizedException(String message) {
        super(ErrorCode.UNAUTHORIZED, message);
    }
}
