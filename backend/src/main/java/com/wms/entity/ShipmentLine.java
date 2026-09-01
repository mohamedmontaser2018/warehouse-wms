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
@Table(name = "shipment_lines")
@Getter
@Setter
@NoArgsConstructor
public class ShipmentLine extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "shipment_id", nullable = false)
    private Shipment shipment;

    @ManyToOne
    @JoinColumn(name = "pick_order_line_id", nullable = false)
    private PickOrderLine pickOrderLine;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "locator_id", nullable = false)
    private Locator locator;

    @Column(name = "quantity_shipped", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantityShipped;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
