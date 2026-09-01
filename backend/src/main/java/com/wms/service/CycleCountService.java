package com.wms.service;

import com.wms.audit.AuditAction;
import com.wms.audit.AuditService;
import com.wms.dto.cyclecount.CountEntryRequest;
import com.wms.dto.cyclecount.CreateCycleCountRequest;
import com.wms.dto.cyclecount.CycleCountLineRequest;
import com.wms.dto.cyclecount.CycleCountResponse;
import com.wms.entity.CycleCount;
import com.wms.entity.CycleCountLine;
import com.wms.entity.InventoryTransaction;
import com.wms.entity.InventoryTransactionType;
import com.wms.entity.Item;
import com.wms.entity.Locator;
import com.wms.entity.Onhand;
import com.wms.entity.User;
import com.wms.entity.Warehouse;
import com.wms.exception.InvalidStateTransitionException;
import com.wms.exception.ResourceNotFoundException;
import com.wms.integration.ExternalWmsClient;
import com.wms.mapper.CycleCountMapper;
import com.wms.notification.NotificationService;
import com.wms.repository.CycleCountLineRepository;
import com.wms.repository.CycleCountRepository;
import com.wms.repository.InventoryTransactionRepository;
import com.wms.repository.ItemRepository;
import com.wms.repository.LocatorRepository;
import com.wms.repository.OnhandRepository;
import com.wms.repository.UserRepository;
import com.wms.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * THE CENTERPIECE #3: cycle count reconciliation.
 *
 * A count line snapshots system_quantity (current on-hand) when created. A
 * worker enters what they physically counted. Posting a variance corrects
 * on-hand to the counted value via a guarded UPDATE keyed on the on-hand
 * quantity observed right before posting (OnhandRepository#trySetQuantity) -
 * if on-hand moved between count-entry and posting (e.g. a concurrent
 * put-away), the guard fails and posting is rejected rather than silently
 * clobbering a newer value - and writes a real, queryable
 * inventory_transactions row (type=CYCLE_COUNT_ADJUSTMENT) recording the
 * exact old and new quantity, so on-hand is corrected exactly and the audit
 * trail explains why.
 */
@Service
@RequiredArgsConstructor
public class CycleCountService {

    private final CycleCountRepository cycleCountRepository;
    private final CycleCountLineRepository cycleCountLineRepository;
    private final WarehouseRepository warehouseRepository;
    private final ItemRepository itemRepository;
    private final LocatorRepository locatorRepository;
    private final OnhandRepository onhandRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final UserRepository userRepository;
    private final CycleCountMapper cycleCountMapper;
    private final AuditService auditService;
    private final ExternalWmsClient externalWmsClient;
    private final NotificationService notificationService;

    @Transactional
    @PreAuthorize("hasAuthority('CYCLECOUNT_CREATE')")
    public CycleCountResponse createCycleCount(CreateCycleCountRequest request, String requestedByUsername) {
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + request.warehouseId()));
        User requestedBy = userRepository.findByUsername(requestedByUsername).orElse(null);

        CycleCount cycleCount = new CycleCount();
        cycleCount.setWarehouse(warehouse);
        cycleCount.setCountedBy(requestedBy);
        cycleCount.setCycleCountNumber("CC-PENDING-" + System.nanoTime());
        cycleCountRepository.saveAndFlush(cycleCount);
        cycleCount.setCycleCountNumber(formatNumber("CC", cycleCount.getId()));

        for (CycleCountLineRequest lineReq : request.lines()) {
            addLine(cycleCount, lineReq);
        }

        auditService.record("cycle_counts", cycleCount.getId(), AuditAction.CYCLE_COUNT_CREATED, null, cycleCount.getCycleCountNumber());

        CycleCount reloaded = cycleCountRepository.findById(cycleCount.getId()).orElseThrow();
        return cycleCountMapper.toResponse(reloaded);
    }

    private void addLine(CycleCount cycleCount, CycleCountLineRequest lineReq) {
        Item item = itemRepository.findByBarcode(lineReq.itemBarcode())
                .orElseThrow(() -> new ResourceNotFoundException("No item found for barcode: " + lineReq.itemBarcode()));
        Locator locator = locatorRepository.findById(lineReq.locatorId())
                .orElseThrow(() -> new ResourceNotFoundException("Locator not found: " + lineReq.locatorId()));

        Onhand onhand = onhandRepository.findByItemIdAndLocatorId(item.getId(), locator.getId()).orElse(null);
        if (onhand == null) {
            // Establish a baseline tracking row for this item/locator so
            // posting later has a stable on-hand row to correct.
            onhandRepository.upsertIncrement(item.getId(), locator.getId(), BigDecimal.ZERO);
            onhand = onhandRepository.findByItemIdAndLocatorId(item.getId(), locator.getId()).orElseThrow();
        }

        CycleCountLine line = new CycleCountLine();
        line.setCycleCount(cycleCount);
        line.setItem(item);
        line.setLocator(locator);
        line.setSystemQuantity(onhand.getQuantity());
        cycleCountLineRepository.saveAndFlush(line);
        cycleCount.getLines().add(line);
    }

    @Transactional
    @PreAuthorize("hasAuthority('CYCLECOUNT_COUNT')")
    public CycleCountResponse enterCount(Long cycleCountId, Long lineId, CountEntryRequest request) {
        CycleCount cycleCount = cycleCountRepository.findById(cycleCountId)
                .orElseThrow(() -> new ResourceNotFoundException("Cycle count not found: " + cycleCountId));
        if ("POSTED".equals(cycleCount.getCountStatus())) {
            throw new InvalidStateTransitionException("Cycle count " + cycleCount.getCycleCountNumber() + " is already posted");
        }

        CycleCountLine line = cycleCountLineRepository.findById(lineId)
                .filter(l -> l.getCycleCount().getId().equals(cycleCountId))
                .orElseThrow(() -> new ResourceNotFoundException("Cycle count line not found: " + lineId));

        line.setCountedQuantity(request.countedQuantity());
        line.setVariance(request.countedQuantity().subtract(line.getSystemQuantity()));
        line.setLineStatus("COUNTED");

        List<CycleCountLine> lines = cycleCountLineRepository.findByCycleCountId(cycleCountId);
        boolean allCounted = lines.stream().allMatch(l -> l.getCountedQuantity() != null);
        cycleCount.setCountStatus(allCounted ? "COUNTED" : "OPEN");

        auditService.record("cycle_count_lines", line.getId(), AuditAction.CYCLE_COUNT_COUNTED,
                "system=" + line.getSystemQuantity(), "counted=" + request.countedQuantity());

        CycleCount reloaded = cycleCountRepository.findById(cycleCountId).orElseThrow();
        return cycleCountMapper.toResponse(reloaded);
    }

    @Transactional
    @PreAuthorize("hasAuthority('CYCLECOUNT_POST')")
    public CycleCountResponse postCycleCount(Long cycleCountId, String postedByUsername) {
        CycleCount cycleCount = cycleCountRepository.findById(cycleCountId)
                .orElseThrow(() -> new ResourceNotFoundException("Cycle count not found: " + cycleCountId));
        if ("POSTED".equals(cycleCount.getCountStatus())) {
            throw new InvalidStateTransitionException("Cycle count " + cycleCount.getCycleCountNumber() + " is already posted");
        }
        if (!"COUNTED".equals(cycleCount.getCountStatus())) {
            throw new InvalidStateTransitionException(
                    "Cycle count " + cycleCount.getCycleCountNumber() + " still has uncounted lines");
        }

        for (CycleCountLine line : cycleCountLineRepository.findByCycleCountId(cycleCountId)) {
            postLine(cycleCount, line);
        }

        // IMPORTANT: every trySetQuantity call above ran as a clearing bulk
        // UPDATE (OnhandRepository#trySetQuantity uses clearAutomatically to
        // guarantee the NEXT read sees the just-committed value rather than a
        // stale first-level-cache copy) - which detaches every entity this
        // method loaded earlier, `cycleCount` included. Mutating that stale
        // reference now would silently fail to persist, so re-fetch fresh,
        // fully-managed instances for the final status update instead.
        CycleCount freshCycleCount = cycleCountRepository.findById(cycleCountId).orElseThrow();
        freshCycleCount.setCountStatus("POSTED");
        freshCycleCount.setPostedBy(userRepository.findByUsername(postedByUsername).orElse(null));
        freshCycleCount.setPostedAt(LocalDateTime.now());
        for (CycleCountLine freshLine : cycleCountLineRepository.findByCycleCountId(cycleCountId)) {
            freshLine.setLineStatus("POSTED");
        }

        auditService.record("cycle_counts", freshCycleCount.getId(), AuditAction.CYCLE_COUNT_POSTED, null, freshCycleCount.getCycleCountNumber());
        externalWmsClient.pushCycleCountPosted(freshCycleCount.getId(), freshCycleCount.getCycleCountNumber());

        CycleCount reloaded = cycleCountRepository.findById(cycleCountId).orElseThrow();
        return cycleCountMapper.toResponse(reloaded);
    }

    /** Performs the guarded on-hand correction and writes the audit transaction; does not mutate line status (see postCycleCount). */
    private void postLine(CycleCount cycleCount, CycleCountLine line) {
        Onhand onhand = onhandRepository.findByItemIdAndLocatorId(line.getItem().getId(), line.getLocator().getId())
                .orElseThrow(() -> new ResourceNotFoundException("On-hand row vanished for cycle count line " + line.getId()));

        BigDecimal oldQuantity = onhand.getQuantity();
        BigDecimal newQuantity = line.getCountedQuantity();

        if (newQuantity.compareTo(onhand.getAllocatedQuantity()) < 0) {
            // The counted quantity is below what's already reserved for a
            // pick order at this locator - correcting on-hand down to it
            // would let more be shipped than physically exists. Reject with
            // a clear, actionable error instead of the raw
            // chk_onhand_not_overallocated constraint violation that would
            // otherwise surface as an opaque 500.
            throw new InvalidStateTransitionException(
                    "Counted quantity " + newQuantity + " for item " + line.getItem().getSku() + " at locator "
                            + line.getLocator().getCode() + " is below the " + onhand.getAllocatedQuantity()
                            + " units already allocated to open pick orders there - resolve or ship those "
                            + "allocations (or recount) before posting this variance");
        }

        if (oldQuantity.compareTo(newQuantity) != 0) {
            int updated = onhandRepository.trySetQuantity(onhand.getId(), oldQuantity, newQuantity);
            if (updated == 0) {
                throw new InvalidStateTransitionException(
                        "On-hand for item " + line.getItem().getSku() + " at locator " + line.getLocator().getCode()
                                + " changed since it was counted - recount required before posting");
            }

            InventoryTransaction txn = new InventoryTransaction();
            txn.setItem(line.getItem());
            txn.setWarehouse(cycleCount.getWarehouse());
            txn.setLocator(line.getLocator());
            txn.setTransactionType(InventoryTransactionType.CYCLE_COUNT_ADJUSTMENT);
            txn.setQuantity(newQuantity.subtract(oldQuantity));
            txn.setOldQuantity(oldQuantity);
            txn.setNewQuantity(newQuantity);
            txn.setSourceType("CYCLE_COUNT_LINE");
            txn.setSourceId(line.getId());
            txn.setNotes("Cycle count " + cycleCount.getCycleCountNumber() + " variance adjustment");
            inventoryTransactionRepository.save(txn);

            notificationService.notifyCycleCountVariance(cycleCount.getCycleCountNumber(), line.getItem().getSku(), line.getVariance());
        }
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('CYCLECOUNT_VIEW')")
    public CycleCountResponse getCycleCount(Long id) {
        return cycleCountMapper.toResponse(cycleCountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cycle count not found: " + id)));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('CYCLECOUNT_VIEW')")
    public List<CycleCountResponse> listAll() {
        return cycleCountRepository.findAll().stream().map(cycleCountMapper::toResponse).toList();
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
