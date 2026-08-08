package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notification_channel_catalog", schema = "massage_reservation")
public class NotificationChannelCatalog extends BaseCodeCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_channel_id")
    private Long notificationChannelId;
}
