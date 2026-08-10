package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.NotificationChannelCatalog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationChannelCatalogRepository
    extends JpaRepository<NotificationChannelCatalog, Long> {}
