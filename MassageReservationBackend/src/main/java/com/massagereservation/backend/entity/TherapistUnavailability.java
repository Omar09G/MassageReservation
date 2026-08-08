package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "therapist_unavailability", schema = "massage_reservation")
public class TherapistUnavailability extends BaseLocalAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "therapist_unavailability_id")
    private Long therapistUnavailabilityId;

    @Column(name = "therapist_user_id", nullable = false)
    private Long therapistUserId;

    @Column(name = "unavailable_start_at_local", nullable = false)
    private LocalDateTime unavailableStartAtLocal;

    @Column(name = "unavailable_end_at_local", nullable = false)
    private LocalDateTime unavailableEndAtLocal;

    @Column(nullable = false, length = 255)
    private String reason;

    @Column(name = "created_by_user_id")
    private Long createdByUserId;

    @Column(name = "updated_by_user_id")
    private Long updatedByUserId;
}
