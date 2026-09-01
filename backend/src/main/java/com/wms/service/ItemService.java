package com.wms.service;

import com.wms.dto.common.ItemDto;
import com.wms.dto.inventory.ItemScanResponse;
import com.wms.entity.Item;
import com.wms.exception.ResourceNotFoundException;
import com.wms.mapper.ItemMapper;
import com.wms.mapper.OnhandMapper;
import com.wms.repository.ItemRepository;
import com.wms.repository.OnhandRepository;
import com.wms.specification.ItemSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Serves the mobile app's core scanning workflow: scan a barcode, get the
 * item plus its on-hand quantity and locator(s) back in one call.
 */
@Service
@RequiredArgsConstructor
public class ItemService {

    private final ItemRepository itemRepository;
    private final OnhandRepository onhandRepository;
    private final ItemMapper itemMapper;
    private final OnhandMapper onhandMapper;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ITEM_VIEW')")
    public ItemDto findByBarcode(String barcode) {
        Item item = itemRepository.findByBarcode(barcode)
                .orElseThrow(() -> new ResourceNotFoundException("No item found for barcode: " + barcode));
        return itemMapper.toDto(item);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ITEM_VIEW')")
    public ItemScanResponse scanByBarcode(String barcode) {
        Item item = itemRepository.findByBarcode(barcode)
                .orElseThrow(() -> new ResourceNotFoundException("No item found for barcode: " + barcode));

        // Every location holding stock for this item, not just the
        // available-to-allocate view - fully allocated stock still exists
        // physically and should be visible to a scanning worker.
        List<com.wms.entity.Onhand> allRows = onhandRepository.findByItemIdAndQuantityGreaterThan(item.getId(), BigDecimal.ZERO);

        BigDecimal totalOnHand = allRows.stream().map(com.wms.entity.Onhand::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAvailable = allRows.stream().map(com.wms.entity.Onhand::getAvailableQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ItemScanResponse(itemMapper.toDto(item), totalOnHand, totalAvailable,
                allRows.stream().map(onhandMapper::toDto).toList());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ITEM_VIEW')")
    public List<ItemDto> listAll() {
        return itemRepository.findAll().stream().map(itemMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('ITEM_VIEW')")
    public List<ItemDto> search(String keyword, String category) {
        Specification<Item> spec = Specification.where(ItemSpecifications.active());
        Specification<Item> kw = ItemSpecifications.keywordMatches(keyword);
        if (kw != null) {
            spec = spec.and(kw);
        }
        Specification<Item> cat = ItemSpecifications.categoryEquals(category);
        if (cat != null) {
            spec = spec.and(cat);
        }
        return itemRepository.findAll(spec).stream().map(itemMapper::toDto).toList();
    }
}
