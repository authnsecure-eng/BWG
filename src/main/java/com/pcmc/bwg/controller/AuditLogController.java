package com.pcmc.bwg.controller;

import com.pcmc.bwg.dto.audit.AuditLogResponse;
import com.pcmc.bwg.dto.report.PagedResponse;
import com.pcmc.bwg.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of the audit trail - see AuditService for where entries are written. */
@RestController
@RequestMapping("/api/admin/audit-logs")
public class AuditLogController {

    private static final Logger log = LoggerFactory.getLogger(AuditLogController.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<AuditLogResponse>> list(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) Long entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("START list page={} size={}", page, size);
        var pageable = PageRequest.of(page, size);
        var result = (entityType != null && entityId != null)
                ? auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId, pageable)
                : auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
        var response = PagedResponse.of(result.map(AuditLogResponse::from));
        log.info("SUCCESS list page={} size={} totalElements={}", page, size, response.getTotalElements());
        return ResponseEntity.ok(response);
    }
}
