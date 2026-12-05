package com.nexus.common.util;

import org.slf4j.MDC;

public final class CorrelationIdUtil {

    public static final String HEADER_NAME = "X-Correlation-ID";
    public static final String MDC_KEY = "correlationId";

    private CorrelationIdUtil() {
    }

    public static String currentOrNone() {
        String value = MDC.get(MDC_KEY);
        return (value == null || value.isBlank()) ? "none" : value;
    }
}
