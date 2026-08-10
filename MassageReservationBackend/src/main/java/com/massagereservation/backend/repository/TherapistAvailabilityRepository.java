package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.TherapistAvailability;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TherapistAvailabilityRepository
    extends JpaRepository<TherapistAvailability, Long> {

  List<TherapistAvailability> findByTherapistUserId(Long therapistUserId);
}
