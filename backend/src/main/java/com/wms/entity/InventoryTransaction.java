package com.wms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Immutable movement/adjustment audit trail. Every quantity-affecting
 * operation (receipt, put-away, pick allocation, ship, transfer, cycle count
 * adjustment) writes exactly one row here in the same transaction as the
 * balance change it explains, so on-hand history is always reconstructable
 * and queryable (see CycleCountService for the CYCLE_COUNT_ADJUSTMENT case,
 * which also records old/new quantity).
 */
@Entity
@Table(name = "inventory_transactions")
@Getter
@Setter
@NoArgsConstructor
public class InventoryTransaction extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @ManyToOne
    @JoinColumn(name = "locator_id")
    private Locator locator;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 30)
    private InventoryTransactionType transactionType;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "old_quantity", precision = 18, scale = 4)
    private BigDecimal oldQuantity;

    @Column(name = "new_quantity", precision = 18, scale = 4)
    private BigDecimal newQuantity;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false, length = 30)
    private String status = "COMPLETED";
}
