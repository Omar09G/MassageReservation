package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.ServiceLocationTypeCatalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceLocationTypeCatalogRepository
    extends JpaRepository<ServiceLocationTypeCatalog, Long> {

  Optional<ServiceLocationTypeCatalog> findByCode(String code);
}
