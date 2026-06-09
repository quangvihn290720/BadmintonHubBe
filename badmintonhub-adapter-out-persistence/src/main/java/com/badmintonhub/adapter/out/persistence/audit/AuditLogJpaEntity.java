package com.badmintonhub.adapter.out.persistence.audit;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
class AuditLogJpaEntity {

    @Id
    private UUID id;
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(name = "action", nullable = false, length = 100)
    private String action;
    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;
    @Column(name = "entity_id")
    private UUID entityId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_value", columnDefinition = "jsonb")
    private String newValue;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    void setId(UUID id) {
        this.id = id;
    }

    void setActorId(UUID actorId) {
        this.actorId = actorId;
    }

    void setAction(String action) {
        this.action = action;
    }

    void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    void setEntityId(UUID entityId) {
        this.entityId = entityId;
    }

    void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    UUID getId() {
        return id;
    }

    UUID getActorId() {
        return actorId;
    }

    String getAction() {
        return action;
    }

    String getEntityType() {
        return entityType;
    }

    UUID getEntityId() {
        return entityId;
    }

    String getNewValue() {
        return newValue;
    }

    LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
