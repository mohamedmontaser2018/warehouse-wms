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

@Entity
@Table(name = "cycle_count_lines")
@Getter
@Setter
@NoArgsConstructor
public class CycleCountLine extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "cycle_count_id", nullable = false)
    private CycleCount cycleCount;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "locator_id", nullable = false)
    private Locator locator;

    /** Snapshot of onhand.quantity taken when the count line was created. */
    @Column(name = "system_quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal systemQuantity;

    @Column(name = "counted_quantity", precision = 18, scale = 4)
    private BigDecimal countedQuantity;

    @Column(precision = 18, scale = 4)
    private BigDecimal variance;

    /** PENDING -> COUNTED -> POSTED. */
    @Column(name = "line_status", nullable = false, length = 30)
    private String lineStatus = "PENDING";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
