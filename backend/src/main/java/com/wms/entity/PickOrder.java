package com.wms.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pick_orders")
@Getter
@Setter
@NoArgsConstructor
public class PickOrder extends BaseEntity {

    @Column(name = "pick_order_number", nullable = false, unique = true, length = 50)
    private String pickOrderNumber;

    @ManyToOne
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "order_type", nullable = false, length = 30)
    private String orderType = "SALES";

    /** CREATED -> PARTIALLY_ALLOCATED|ALLOCATED -> PICKING -> PICKED -> SHIPPED (or CANCELLED). */
    @Column(name = "pick_status", nullable = false, length = 30)
    private String pickStatus = "CREATED";

    @ManyToOne
    @JoinColumn(name = "requested_by")
    private User requestedBy;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @OneToMany(mappedBy = "pickOrder", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<PickOrderLine> lines = new ArrayList<>();
}
