package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "notification_status_catalog", schema = "massage_reservation")
public class NotificationStatusCatalog extends BaseCodeCatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_status_id")
    private Long notificationStatusId;
}
