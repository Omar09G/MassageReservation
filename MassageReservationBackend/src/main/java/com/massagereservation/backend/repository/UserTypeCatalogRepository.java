package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.UserTypeCatalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserTypeCatalogRepository extends JpaRepository<UserTypeCatalog, Long> {

    Optional<UserTypeCatalog> findByCode(String code);
}
