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
 * Current on-hand balance per item/locator - the centerpiece balance table.
 * Mutated exclusively through guarded/atomic SQL:
 *  - {@code quantity} via OnhandRepository#upsertIncrement
 *    (INSERT ... ON CONFLICT DO UPDATE), driven by put-away.
 *  - {@code allocatedQuantity} via OnhandRepository#tryAllocate
 *    (UPDATE ... WHERE quantity - allocated_quantity >= :qty), driven by
 *    pick-order allocation.
 * Never mutate these fields via a plain JPA setter+save() in service code -
 * that would reintroduce the read-modify-write race these guarded queries
 * exist to prevent.
 */
@Entity
@Table(name = "onhand")
@Getter
@Setter
@NoArgsConstructor
public class Onhand extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "locator_id", nullable = false)
    private Locator locator;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity = BigDecimal.ZERO;

    @Column(name = "allocated_quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal allocatedQuantity = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    public BigDecimal getAvailableQuantity() {
        return quantity.subtract(allocatedQuantity);
    }
}
