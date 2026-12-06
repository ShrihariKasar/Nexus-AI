package com.nexus.security.audit;

import com.nexus.common.util.CorrelationIdUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Structured security audit logger for authentication, consent, DSAR, and rate-limit events.
 * Never logs raw credentials, tokens, or PII secrets.
 */
@Component
public class SecurityAuditLogger {

    private static final Logger AUDIT_LOG = LoggerFactory.getLogger("SECURITY_AUDIT");

    public void logEvent(String action, UUID userId, String details) {
        AUDIT_LOG.info("auditAction={} userId={} corrId={} details={}",
                action,
                userId != null ? userId : "anonymous",
                CorrelationIdUtil.currentOrNone(),
                details != null ? details : "");
    }
}
