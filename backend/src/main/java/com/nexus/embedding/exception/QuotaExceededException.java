package com.nexus.embedding.exception;

import com.nexus.common.exception.ErrorCode;
import com.nexus.common.exception.NexusException;

public class QuotaExceededException extends NexusException {

    public QuotaExceededException(String message) {
        super(ErrorCode.QUOTA_EXCEEDED, message);
    }
}
