package com.payflow.audit;

import com.payflow.audit.domain.AuditLog;
import com.payflow.auth.AuthPrincipal;
import com.payflow.common.tenant.TenantContext;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes immutable audit records for critical actions. Actor and organization are
 * derived from the current security context, so callers only supply what happened.
 */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String action, String entityType, UUID entityId, String message) {
        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setMessage(message);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthPrincipal principal) {
            log.setActorId(principal.id());
            log.setActorEmail(principal.email());
        }
        TenantContext.current().ifPresent(log::setOrganizationId);
        repository.save(log);
    }
}
