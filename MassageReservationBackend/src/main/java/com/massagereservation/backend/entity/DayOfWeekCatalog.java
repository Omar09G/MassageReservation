package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "day_of_week_catalog", schema = "massage_reservation")
public class DayOfWeekCatalog extends BaseLocalAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "day_of_week_id")
    private Long dayOfWeekId;

    @Column(name = "iso_day_number", nullable = false, unique = true)
    private Short isoDayNumber;

    @Column(nullable = false, unique = true, length = 15)
    private String code;

    @Column(nullable = false, length = 30)
    private String name;
}
