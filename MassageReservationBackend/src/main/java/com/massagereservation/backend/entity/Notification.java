package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "notification", schema = "massage_reservation")
public class Notification extends BaseLocalAuditEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "notification_id")
  private Long notificationId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "reservation_id")
  private Reservation reservation;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "sender_user_id")
  private AppUser senderUser;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "recipient_user_id", nullable = false)
  private AppUser recipientUser;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "therapist_user_id")
  private AppUser therapistUser;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "customer_user_id")
  private AppUser customerUser;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "notification_channel_id", nullable = false)
  private NotificationChannelCatalog channel;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "notification_status_id", nullable = false)
  private NotificationStatusCatalog status;

  @Column(name = "notification_type", nullable = false, length = 50)
  private String type;

  @Column(nullable = false, length = 150)
  private String title;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String message;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload_json", columnDefinition = "jsonb")
  private String payloadJson;

  @Column(name = "sent_at_local")
  private LocalDateTime sentAtLocal;

  @Column(name = "read_at_local")
  private LocalDateTime readAtLocal;
}
