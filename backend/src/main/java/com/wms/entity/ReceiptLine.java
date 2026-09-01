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
@Table(name = "receipt_lines")
@Getter
@Setter
@NoArgsConstructor
public class ReceiptLine extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "receipt_id", nullable = false)
    private Receipt receipt;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "lot_id")
    private Lot lot;

    @Column(name = "quantity_expected", precision = 18, scale = 4)
    private BigDecimal quantityExpected;

    @Column(name = "quantity_received", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantityReceived = BigDecimal.ZERO;

    @Column(name = "quantity_put_away", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantityPutAway = BigDecimal.ZERO;

    @Column(name = "line_status", nullable = false, length = 30)
    private String lineStatus = "PENDING";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
