package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "massage_category_catalog", schema = "massage_reservation")
public class MassageCategoryCatalog extends BaseCodeCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "massage_category_id")
    private Long massageCategoryId;

    @Column(nullable = false)
    private Boolean active = true;
}
