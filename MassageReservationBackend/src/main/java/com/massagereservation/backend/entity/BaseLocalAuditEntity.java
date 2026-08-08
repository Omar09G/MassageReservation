package com.massagereservation.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseLocalAuditEntity {

    @CreatedDate
    @Column(name = "created_at_local", nullable = false, updatable = false)
    private LocalDateTime createdAtLocal;

    @LastModifiedDate
    @Column(name = "updated_at_local", nullable = false)
    private LocalDateTime updatedAtLocal;
}
