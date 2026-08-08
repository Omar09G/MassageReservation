package com.massagereservation.backend.repository;

import com.massagereservation.backend.entity.UserStatusCatalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserStatusCatalogRepository extends JpaRepository<UserStatusCatalog, Long> {

    Optional<UserStatusCatalog> findByCode(String code);
}
