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
@Table(name = "pick_order_lines")
@Getter
@Setter
@NoArgsConstructor
public class PickOrderLine extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "pick_order_id", nullable = false)
    private PickOrder pickOrder;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "quantity_requested", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantityRequested;

    @Column(name = "quantity_allocated", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantityAllocated = BigDecimal.ZERO;

    @Column(name = "quantity_picked", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantityPicked = BigDecimal.ZERO;

    /** PENDING -> PARTIALLY_ALLOCATED|ALLOCATED -> PICKED -> SHIPPED. */
    @Column(name = "line_status", nullable = false, length = 30)
    private String lineStatus = "PENDING";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
