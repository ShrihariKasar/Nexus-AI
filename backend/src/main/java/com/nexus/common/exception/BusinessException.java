package com.nexus.common.exception;

public class BusinessException extends NexusException {

    public BusinessException(String message) {
        super(ErrorCode.BUSINESS_RULE_VIOLATION, message);
    }
}
