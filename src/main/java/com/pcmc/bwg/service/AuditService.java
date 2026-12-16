package com.pcmc.bwg.service;

import com.pcmc.bwg.entity.AuditLog;
import com.pcmc.bwg.repository.AdminRepository;
import com.pcmc.bwg.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records who did what to which record - previously the only trace of admin
 * actions (approving/rejecting a survey, activating/deactivating an officer)
 * was the generic per-request access log, with no durable "who changed this"
 * record a future audit/VAPT review could rely on.
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository auditLogRepository;
    private final AdminRepository adminRepository;

    public AuditService(AuditLogRepository auditLogRepository, AdminRepository adminRepository) {
        this.auditLogRepository = auditLogRepository;
        this.adminRepository = adminRepository;
    }

    @Transactional
    public void record(String action, String entityType, Long entityId, String details) {
        try {
            AuditLog entry = new AuditLog();
            entry.setActorType(currentActorType());
            Long actorId = currentActorId();
            entry.setActorId(actorId);
            entry.setActorName(resolveActorName(actorId));
            entry.setAction(action);
            entry.setEntityType(entityType);
            entry.setEntityId(entityId);
            entry.setDetails(details);
            auditLogRepository.save(entry);
        } catch (RuntimeException ex) {
            // Never let an audit-log write failure take down the actual action it
            // is recording (e.g. a survey status update should still succeed).
            log.error("Failed to write audit log entry for action={} entityType={} entityId={} - {}",
                    action, entityType, entityId, ex.getMessage(), ex);
        }
    }

    private String currentActorType() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return "SYSTEM";
        }
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return isAdmin ? "ADMIN" : "SURVEY_OFFICER";
    }

    private Long currentActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(auth.getPrincipal()));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String resolveActorName(Long actorId) {
        if (actorId == null) {
            return null;
        }
        return adminRepository.findById(actorId).map(a -> a.getUsername()).orElse(null);
    }
}
