package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.TherapistBookingPolicy;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TherapistBookingPolicyRepository
    extends JpaRepository<TherapistBookingPolicy, Long> {

  Optional<TherapistBookingPolicy> findByTherapistUserId(Long therapistUserId);
}
