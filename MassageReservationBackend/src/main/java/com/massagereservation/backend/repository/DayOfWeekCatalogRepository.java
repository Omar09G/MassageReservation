package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.DayOfWeekCatalog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DayOfWeekCatalogRepository extends JpaRepository<DayOfWeekCatalog, Long> {
}
