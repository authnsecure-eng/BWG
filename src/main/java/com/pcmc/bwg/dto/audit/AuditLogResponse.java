package com.pcmc.bwg.dto.audit;

import com.pcmc.bwg.entity.AuditLog;

import java.time.OffsetDateTime;

public class AuditLogResponse {

    private Long id;
    private String actorType;
    private Long actorId;
    private String actorName;
    private String action;
    private String entityType;
    private Long entityId;
    private String details;
    private OffsetDateTime createdAt;

    public static AuditLogResponse from(AuditLog log) {
        AuditLogResponse dto = new AuditLogResponse();
        dto.id = log.getId();
        dto.actorType = log.getActorType();
        dto.actorId = log.getActorId();
        dto.actorName = log.getActorName();
        dto.action = log.getAction();
        dto.entityType = log.getEntityType();
        dto.entityId = log.getEntityId();
        dto.details = log.getDetails();
        dto.createdAt = log.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getActorType() {
        return actorType;
    }

    public Long getActorId() {
        return actorId;
    }

    public String getActorName() {
        return actorName;
    }

    public String getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public String getDetails() {
        return details;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
