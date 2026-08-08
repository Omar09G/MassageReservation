package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.Reservation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByCustomerUserUserId(Long userId);

    List<Reservation> findByTherapistUserUserId(Long userId);
}
