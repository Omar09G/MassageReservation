package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.AppUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

  Optional<AppUser> findByEmailIgnoreCase(String email);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByUserIdAndActiveTrue(Long userId);

  List<AppUser> findByUserType_CodeAndActiveTrueOrderByFirstNameAsc(String userTypeCode);
}
