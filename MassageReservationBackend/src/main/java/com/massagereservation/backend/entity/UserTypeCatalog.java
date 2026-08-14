package com.massagereservation.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "user_type_catalog", schema = "massage_reservation")
public class UserTypeCatalog extends BaseCodeCatalogEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "user_type_id")
  private Long userTypeId;

  @Column(nullable = false)
  private Boolean active = true;
}
