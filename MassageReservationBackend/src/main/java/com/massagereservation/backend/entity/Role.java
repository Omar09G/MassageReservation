package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "role", schema = "massage_reservation")
public class Role extends BaseCodeCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "role_id")
    private Long roleId;

    @Column(name = "is_system", nullable = false)
    private Boolean system = true;

    @Column(nullable = false)
    private Boolean active = true;
}
