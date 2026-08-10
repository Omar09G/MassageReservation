package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.ReservationStatusCatalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationStatusCatalogRepository
    extends JpaRepository<ReservationStatusCatalog, Long> {

  Optional<ReservationStatusCatalog> findByCode(String code);
}
