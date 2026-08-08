package com.massagereservation.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "massage_package", schema = "massage_reservation")
public class MassagePackage extends BaseLocalAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "massage_package_id")
    private Long massagePackageId;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "total_duration_minutes", nullable = false)
    private Short totalDurationMinutes;

    @Column(name = "local_price", nullable = false)
    private BigDecimal localPrice;

    @Column(name = "home_service_extra_pct", nullable = false)
    private BigDecimal homeServiceExtraPct;

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Column(name = "allows_local_service", nullable = false)
    private Boolean allowsLocalService = true;

    @Column(name = "allows_home_service", nullable = false)
    private Boolean allowsHomeService = true;

    @Column(nullable = false)
    private Boolean active = true;
}
