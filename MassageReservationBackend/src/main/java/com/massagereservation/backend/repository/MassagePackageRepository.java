package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.MassagePackage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MassagePackageRepository extends JpaRepository<MassagePackage, Long> {

  List<MassagePackage> findByActiveTrueOrderByNameAsc();
}
