package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "service_location_type_catalog", schema = "massage_reservation")
public class ServiceLocationTypeCatalog extends BaseCodeCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "service_location_type_id")
    private Long serviceLocationTypeId;
}
