package com.wms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * A physical put-away location. {@code currentQuantity} is a denormalized,
 * transactionally-maintained total (summed across every item stored here) -
 * see LocatorRepository#tryReserveCapacity for the guarded update that keeps
 * it consistent with {@code maxCapacity} under concurrent put-away scans.
 * Application code should never write currentQuantity directly.
 */
@Entity
@Table(name = "locators")
@Getter
@Setter
@NoArgsConstructor
public class Locator extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "subinventory_id", nullable = false)
    private Subinventory subinventory;

    @ManyToOne
    @JoinColumn(name = "zone_id")
    private Zone zone;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(name = "max_capacity", precision = 18, scale = 4)
    private BigDecimal maxCapacity;

    @Column(name = "current_quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal currentQuantity = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
