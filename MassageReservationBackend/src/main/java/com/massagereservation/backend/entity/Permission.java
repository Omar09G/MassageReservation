package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "permission", schema = "massage_reservation")
public class Permission extends BaseLocalAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "permission_id")
    private Long permissionId;

    @Column(name = "module_key", nullable = false, length = 60)
    private String moduleKey;

    @Column(name = "action_key", nullable = false, length = 60)
    private String actionKey;

    @Column(nullable = false, unique = true, length = 150)
    private String code;

    @Column(length = 255)
    private String description;
}
