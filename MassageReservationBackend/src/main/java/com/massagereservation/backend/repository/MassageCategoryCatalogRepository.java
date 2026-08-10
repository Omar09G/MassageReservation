package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.MassageCategoryCatalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MassageCategoryCatalogRepository
    extends JpaRepository<MassageCategoryCatalog, Long> {

  Optional<MassageCategoryCatalog> findByCode(String code);
}
