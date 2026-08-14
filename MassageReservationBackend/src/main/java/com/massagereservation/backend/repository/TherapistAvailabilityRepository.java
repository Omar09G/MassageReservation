package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.TherapistAvailability;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TherapistAvailabilityRepository
    extends JpaRepository<TherapistAvailability, Long> {

  @EntityGraph(attributePaths = {"dayOfWeek", "serviceLocationType"})
  Page<TherapistAvailability> findByTherapistUserId(Long therapistUserId, Pageable pageable);
}
