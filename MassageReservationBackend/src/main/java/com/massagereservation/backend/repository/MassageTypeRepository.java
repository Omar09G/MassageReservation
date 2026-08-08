package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.MassageType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MassageTypeRepository extends JpaRepository<MassageType, Long> {
}
