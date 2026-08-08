package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "therapist_booking_policy", schema = "massage_reservation")
public class TherapistBookingPolicy extends BaseLocalAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "therapist_booking_policy_id")
    private Long therapistBookingPolicyId;

    @Column(name = "therapist_user_id", nullable = false, unique = true)
    private Long therapistUserId;

    @Column(name = "min_booking_time_local", nullable = false)
    private LocalTime minBookingTimeLocal;

    @Column(name = "max_booking_time_local", nullable = false)
    private LocalTime maxBookingTimeLocal;

    @Column(name = "slot_interval_minutes", nullable = false)
    private Short slotIntervalMinutes;

    @Column(name = "min_advance_hours", nullable = false)
    private Short minAdvanceHours;

    @Column(name = "max_advance_days", nullable = false)
    private Short maxAdvanceDays;

    @Column(name = "default_session_minutes", nullable = false)
    private Short defaultSessionMinutes;

    @Column(name = "created_by_user_id")
    private Long createdByUserId;

    @Column(name = "updated_by_user_id")
    private Long updatedByUserId;
}
