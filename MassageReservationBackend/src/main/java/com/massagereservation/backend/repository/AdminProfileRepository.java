package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.AdminProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminProfileRepository extends JpaRepository<AdminProfile, Long> {
  AdminProfile findByUserUserId(Long userId);
}
