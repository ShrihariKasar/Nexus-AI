package com.nexus.common.exception;

public class ConflictException extends NexusException {

    public ConflictException(String message) {
        super(ErrorCode.CONFLICT, message);
    }
}
