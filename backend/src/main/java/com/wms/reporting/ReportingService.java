package com.wms.reporting;

import com.wms.dto.inventory.InventoryTransactionDto;
import com.wms.dto.inventory.OnhandDto;
import com.wms.entity.Onhand;
import com.wms.mapper.OnhandMapper;
import com.wms.repository.InventoryTransactionRepository;
import com.wms.repository.OnhandRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Read-only cross-cutting inventory views: full on-hand listing, per-item
 * aggregate summary, and transaction history - the reporting seam kept
 * separate from the transactional services above so query shaping can
 * evolve independently of the write-path guards.
 */
@Service
@RequiredArgsConstructor
public class ReportingService {

    private final OnhandRepository onhandRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final OnhandMapper onhandMapper;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('INVENTORY_VIEW')")
    public List<OnhandDto> listOnhand() {
        return onhandRepository.findAll().stream()
                .filter(o -> o.getQuantity().signum() > 0)
                .map(onhandMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('INVENTORY_VIEW')")
    public List<OnhandSummaryDto> onhandSummary() {
        Map<Long, List<Onhand>> byItem = onhandRepository.findAll().stream()
                .filter(o -> o.getQuantity().signum() > 0)
                .collect(Collectors.groupingBy(o -> o.getItem().getId()));

        return byItem.values().stream()
                .map(rows -> {
                    var item = rows.get(0).getItem();
                    BigDecimal totalQty = rows.stream().map(Onhand::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal totalAllocated = rows.stream().map(Onhand::getAllocatedQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new OnhandSummaryDto(item.getId(), item.getSku(), item.getBarcode(),
                            totalQty, totalAllocated, totalQty.subtract(totalAllocated));
                })
                .sorted(Comparator.comparing(OnhandSummaryDto::itemSku))
                .toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('INVENTORY_VIEW')")
    public List<InventoryTransactionDto> transactionHistory(Long itemId) {
        return inventoryTransactionRepository.findByItemIdOrderByCreatedAtDesc(itemId).stream()
                .map(t -> new InventoryTransactionDto(t.getId(), t.getItem().getId(), t.getItem().getSku(),
                        t.getTransactionType().name(), t.getQuantity(), t.getOldQuantity(), t.getNewQuantity(),
                        t.getSourceType(), t.getSourceId(), t.getNotes(), t.getCreatedAt()))
                .toList();
    }
}
