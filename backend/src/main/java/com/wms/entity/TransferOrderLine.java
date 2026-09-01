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
@Table(name = "transfer_order_lines")
@Getter
@Setter
@NoArgsConstructor
public class TransferOrderLine extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "transfer_order_id", nullable = false)
    private TransferOrder transferOrder;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "from_locator_id", nullable = false)
    private Locator fromLocator;

    @ManyToOne
    @JoinColumn(name = "to_locator_id", nullable = false)
    private Locator toLocator;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "line_status", nullable = false, length = 30)
    private String lineStatus = "PENDING";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
