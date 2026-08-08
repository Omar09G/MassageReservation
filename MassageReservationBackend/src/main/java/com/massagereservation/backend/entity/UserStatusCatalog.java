package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "user_status_catalog", schema = "massage_reservation")
public class UserStatusCatalog extends BaseCodeCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_status_id")
    private Long userStatusId;

    @Column(nullable = false)
    private Boolean active = true;
}
