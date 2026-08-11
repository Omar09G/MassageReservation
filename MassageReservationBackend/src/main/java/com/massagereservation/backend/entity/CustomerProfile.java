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
@Table(name = "customer_profile", schema = "massage_reservation")
public class CustomerProfile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "customer_profile_id")
  private Long customerProfileId;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", nullable = false)
  private AppUser user;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "preferred_notification_channel_id", nullable = false)
  private NotificationChannelCatalog preferredNotificationChannel;

  @Column(name = "emergency_contact_name", length = 100)
  private String emergencyContactName;

  @Column(name = "emergency_contact_phone", length = 25)
  private String emergencyContactPhone;

  @Column(name = "medical_notes", length = 500)
  private String medicalNotes;

  @Column(name = "created_at_local")
  private LocalDateTime createdAtLocal;

  @Column(name = "updated_at_local")
  private LocalDateTime updatedAtLocal;
}
