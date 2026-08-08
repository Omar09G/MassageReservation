package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reservation_status_catalog", schema = "massage_reservation")
public class ReservationStatusCatalog extends BaseCodeCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_status_id")
    private Long reservationStatusId;

    @Column(name = "is_terminal", nullable = false)
    private Boolean terminal = false;
}
