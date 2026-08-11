package com.massagereservation.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reservation", schema = "massage_reservation")
public class Reservation extends BaseLocalAuditEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "reservation_id")
  private Long reservationId;

  @Column(nullable = false, unique = true, length = 40)
  private String folio;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "customer_user_id", nullable = false)
  private AppUser customerUser;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "therapist_user_id", nullable = false)
  private AppUser therapistUser;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "massage_type_id")
  private MassageType massageType;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "massage_package_id")
  private MassagePackage massagePackage;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "service_location_type_id", nullable = false)
  private ServiceLocationTypeCatalog serviceLocationType;

  @Column(name = "service_address_line", length = 180)
  private String serviceAddressLine;

  @Column(name = "service_neighborhood", length = 120)
  private String serviceNeighborhood;

  @Column(name = "service_city", length = 120)
  private String serviceCity;

  @Column(name = "service_state", length = 120)
  private String serviceState;

  @Column(name = "service_postal_code", length = 12)
  private String servicePostalCode;

  @Column(name = "service_reference", length = 255)
  private String serviceReference;

  @Column(name = "scheduled_start_at_local", nullable = false)
  private LocalDateTime scheduledStartAtLocal;

  @Column(name = "scheduled_end_at_local", nullable = false)
  private LocalDateTime scheduledEndAtLocal;

  @Column(name = "requested_duration_minutes", nullable = false)
  private Short requestedDurationMinutes;

  @Column(name = "base_price", nullable = false)
  private BigDecimal basePrice;

  @Column(name = "home_service_extra_pct", nullable = false)
  private BigDecimal homeServiceExtraPct;

  @Column(name = "home_service_extra_amount", nullable = false)
  private BigDecimal homeServiceExtraAmount;

  @Column(name = "total_price", nullable = false)
  private BigDecimal totalPrice;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "reservation_status_id", nullable = false)
  private ReservationStatusCatalog reservationStatus;

  @Column(name = "customer_notes", columnDefinition = "TEXT")
  private String customerNotes;

  @Column(name = "therapist_notes", columnDefinition = "TEXT")
  private String therapistNotes;

  @Column(name = "approved_at_local")
  private LocalDateTime approvedAtLocal;

  @Column(name = "cancelled_at_local")
  private LocalDateTime cancelledAtLocal;

  @Column(name = "completed_at_local")
  private LocalDateTime completedAtLocal;

  @Column(name = "created_by_user_id")
  private Long createdByUserId;

  @Column(name = "updated_by_user_id")
  private Long updatedByUserId;
}
