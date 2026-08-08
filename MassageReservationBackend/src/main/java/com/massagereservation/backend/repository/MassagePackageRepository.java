package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.MassagePackage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MassagePackageRepository extends JpaRepository<MassagePackage, Long> {
}
