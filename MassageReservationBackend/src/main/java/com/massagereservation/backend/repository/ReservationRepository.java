package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.Reservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

  @EntityGraph(
      attributePaths = {
        "customerUser",
        "therapistUser",
        "massageType",
        "massagePackage",
        "serviceLocationType",
        "reservationStatus"
      })
  Page<Reservation> findByCustomerUserUserId(Long userId, Pageable pageable);

  @EntityGraph(
      attributePaths = {
        "customerUser",
        "therapistUser",
        "massageType",
        "massagePackage",
        "serviceLocationType",
        "reservationStatus"
      })
  Page<Reservation> findByTherapistUserUserId(Long userId, Pageable pageable);
}
