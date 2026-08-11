package com.massagereservation.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "therapist_profile", schema = "massage_reservation")
public class TherapistProfile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "therapist_profile_id")
  private Long therapistProfileId;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUser user;

  @Column(name = "professional_license", length = 50)
  private String professionalLicense;

  @Column(name = "biography", length = 500)
  private String biography;

  @Column(name = "years_of_experience")
  private Integer yearsOfExperience;

  @Column(name = "can_local_service")
  private Boolean canLocalService;

  @Column(name = "can_home_service")
  private Boolean canHomeService;

  @Column(name = "home_service_extra_pct")
  private Double homeServiceExtraPct;

  @Column(name = "base_currency_code", length = 3)
  private String baseCurrencyCode;

  @Column(name = "approval_required")
  private Boolean approvalRequired;

  @Column(name = "created_at_local")
  private LocalDateTime createdAtLocal;

  @Column(name = "updated_at_local")
  private LocalDateTime updatedAtLocal;
}
