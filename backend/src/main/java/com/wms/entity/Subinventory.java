package com.wms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "subinventories")
@Getter
@Setter
@NoArgsConstructor
public class Subinventory extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "subinventory_type", nullable = false, length = 30)
    private String subinventoryType = "GENERAL";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
