package com.wms.support;

import com.wms.entity.Item;
import com.wms.entity.Locator;
import com.wms.entity.Subinventory;
import com.wms.entity.Warehouse;
import com.wms.repository.ItemRepository;
import com.wms.repository.LocatorRepository;
import com.wms.repository.SubinventoryRepository;
import com.wms.repository.WarehouseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Builds real rows against the seeded reference data from
 * V2__seed_rbac_and_masters.sql (warehouse WH-MAIN, subinventory GENERAL,
 * items ITEM-10021/10022/10023), plus helpers to mint a fresh, test-isolated
 * locator with a specific capacity so concurrency tests don't interfere with
 * each other via shared seed rows.
 */
@Component
public class TestDataFactory {

    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private SubinventoryRepository subinventoryRepository;
    @Autowired
    private LocatorRepository locatorRepository;
    @Autowired
    private ItemRepository itemRepository;

    public Warehouse mainWarehouse() {
        return warehouseRepository.findByCode("WH-MAIN").orElseThrow();
    }

    public Subinventory generalSubinventory() {
        return subinventoryRepository.findByWarehouseId(mainWarehouse().getId()).stream()
                .filter(s -> "GENERAL".equals(s.getCode()))
                .findFirst().orElseThrow();
    }

    public Item item10021() {
        return itemRepository.findByBarcode("ITEM-10021").orElseThrow();
    }

    public Item item10022() {
        return itemRepository.findByBarcode("ITEM-10022").orElseThrow();
    }

    /** Creates a brand-new, uniquely-coded locator so a test's capacity math can't be polluted by other tests. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Locator newLocator(BigDecimal maxCapacity) {
        Locator locator = new Locator();
        locator.setSubinventory(generalSubinventory());
        locator.setCode("TEST-LOC-" + System.nanoTime());
        locator.setMaxCapacity(maxCapacity);
        return locatorRepository.saveAndFlush(locator);
    }

    /**
     * Creates a brand-new item with a unique barcode. Pick allocation
     * deliberately searches on-hand for an item ACROSS every locator in the
     * warehouse (that's the whole point - richest-available-first), so a
     * test asserting "exactly N units of this item exist system-wide" needs
     * a dedicated item: the shared seeded items (ITEM-10021/22/23) can
     * legitimately carry left-over on-hand from OTHER test classes sharing
     * this same, non-rolled-back database.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Item newItem() {
        String unique = String.valueOf(System.nanoTime());
        Item item = new Item();
        item.setSku("TEST-SKU-" + unique);
        item.setBarcode("TEST-ITEM-" + unique);
        item.setName("Test Item " + unique);
        item.setUom("EA");
        return itemRepository.saveAndFlush(item);
    }
}
