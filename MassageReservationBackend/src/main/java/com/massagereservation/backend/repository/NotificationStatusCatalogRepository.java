package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.NotificationStatusCatalog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationStatusCatalogRepository
    extends JpaRepository<NotificationStatusCatalog, Long> {}
