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
 * Which on-hand row (i.e. which locator) a pick order line's allocation was
 * reserved from. A line can span more than one locator when no single
 * locator holds enough available quantity - a partial split.
 */
@Entity
@Table(name = "pick_order_line_allocations")
@Getter
@Setter
@NoArgsConstructor
public class PickOrderLineAllocation extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "pick_order_line_id", nullable = false)
    private PickOrderLine pickOrderLine;

    @ManyToOne
    @JoinColumn(name = "onhand_id", nullable = false)
    private Onhand onhand;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "locator_id", nullable = false)
    private Locator locator;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
