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
@Table(name = "serial_numbers")
@Getter
@Setter
@NoArgsConstructor
public class SerialNumber extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(name = "serial_number", nullable = false, unique = true, length = 100)
    private String serialNumber;

    @ManyToOne
    @JoinColumn(name = "locator_id")
    private Locator locator;

    @Column(name = "serial_status", nullable = false, length = 30)
    private String serialStatus = "AVAILABLE";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
