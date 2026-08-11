package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.TherapistProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TherapistProfileRepository extends JpaRepository<TherapistProfile, Long> {

  TherapistProfile findByUserUserId(Long userId);
}
