package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "therapist_availability", schema = "massage_reservation")
public class TherapistAvailability extends BaseLocalAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "therapist_availability_id")
    private Long therapistAvailabilityId;

    @Column(name = "therapist_user_id", nullable = false)
    private Long therapistUserId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "day_of_week_id", nullable = false)
    private DayOfWeekCatalog dayOfWeek;

    @Column(name = "start_time_local", nullable = false)
    private LocalTime startTimeLocal;

    @Column(name = "end_time_local", nullable = false)
    private LocalTime endTimeLocal;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_location_type_id")
    private ServiceLocationTypeCatalog serviceLocationType;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_by_user_id")
    private Long createdByUserId;

    @Column(name = "updated_by_user_id")
    private Long updatedByUserId;
}
