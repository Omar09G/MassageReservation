package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.NotificationStatusCatalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationStatusCatalogRepository
    extends JpaRepository<NotificationStatusCatalog, Long> {
  Optional<NotificationStatusCatalog> findByCode(String code);
}
