package com.nexus.common.filter;

import com.nexus.common.util.CorrelationIdUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    private static final int MAX_CORRELATION_ID_LENGTH = 64;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String correlationId = resolveCorrelationId(request.getHeader(CorrelationIdUtil.HEADER_NAME));
        MDC.put(CorrelationIdUtil.MDC_KEY, correlationId);
        response.setHeader(CorrelationIdUtil.HEADER_NAME, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(CorrelationIdUtil.MDC_KEY);
        }
    }

    private String resolveCorrelationId(String incoming) {
        if (incoming != null && !incoming.isBlank() && incoming.length() <= MAX_CORRELATION_ID_LENGTH) {
            return incoming.trim();
        }
        return UUID.randomUUID().toString();
    }
}
