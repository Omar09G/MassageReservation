package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "audit_event", schema = "massage_reservation")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_event_id")
    private Long auditEventId;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(name = "actor_role_id")
    private Long actorRoleId;

    @Column(name = "customer_user_id")
    private Long customerUserId;

    @Column(name = "therapist_user_id")
    private Long therapistUserId;

    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(name = "entity_table", nullable = false, length = 100)
    private String entityTable;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "action_code", nullable = false, length = 80)
    private String actionCode;

    @Column(name = "event_description", nullable = false, length = 255)
    private String eventDescription;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_values_json", columnDefinition = "jsonb")
    private String oldValuesJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_values_json", columnDefinition = "jsonb")
    private String newValuesJson;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "admin_only", nullable = false)
    private Boolean adminOnly = true;

    @Column(name = "created_at_local", nullable = false)
    private LocalDateTime createdAtLocal;
}
