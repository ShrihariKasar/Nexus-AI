package com.nexus.embedding.exception;

import com.nexus.common.exception.ErrorCode;
import com.nexus.common.exception.NexusException;

public class EmbeddingServiceException extends NexusException {

    private final boolean retryable;

    public EmbeddingServiceException(String message, boolean retryable) {
        super(ErrorCode.SERVICE_UNAVAILABLE, message);
        this.retryable = retryable;
    }

    public EmbeddingServiceException(String message, boolean retryable, Throwable cause) {
        super(ErrorCode.SERVICE_UNAVAILABLE, message, cause);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
