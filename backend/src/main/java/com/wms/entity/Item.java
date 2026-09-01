package com.wms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "items")
@Getter
@Setter
@NoArgsConstructor
public class Item extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    /** Scanned by the mobile app; unique, matched by GET /api/items/by-barcode/{barcode}. */
    @Column(nullable = false, unique = true, length = 100)
    private String barcode;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 20)
    private String uom = "EA";

    @Column(length = 50)
    private String category;

    @Column(name = "lot_controlled", nullable = false)
    private boolean lotControlled = false;

    @Column(name = "serial_controlled", nullable = false)
    private boolean serialControlled = false;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
