package com.wms.service;

import com.wms.audit.AuditAction;
import com.wms.audit.AuditService;
import com.wms.dto.putaway.PutAwayRequest;
import com.wms.dto.putaway.PutAwayResponse;
import com.wms.entity.InventoryTransaction;
import com.wms.entity.InventoryTransactionType;
import com.wms.entity.Item;
import com.wms.entity.Locator;
import com.wms.entity.Onhand;
import com.wms.entity.ReceiptLine;
import com.wms.exception.CapacityExceededException;
import com.wms.exception.OverPutAwayException;
import com.wms.exception.ResourceNotFoundException;
import com.wms.repository.InventoryTransactionRepository;
import com.wms.repository.ItemRepository;
import com.wms.repository.LocatorRepository;
import com.wms.repository.OnhandRepository;
import com.wms.repository.ReceiptLineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * THE CENTERPIECE: scan-driven put-away with a locator capacity/conflict
 * guard, atomic on-hand accumulation, and a guarded over-putaway check.
 *
 * A worker scans an item's barcode, scans (or already knows, from the
 * receipt) the destination locator, enters a quantity, and submits. In one
 * transaction, this method:
 *
 *   1. Atomically increments receipt_lines.quantity_put_away via a guarded
 *      UPDATE ... WHERE quantity_put_away + :qty <= quantity_received
 *      (ReceiptLineRepository#tryIncrementPutAway). 0 rows updated ->
 *      OverPutAwayException - this scan would put away more than was ever
 *      received on this line.
 *   2. Atomically reserves capacity on the destination locator via a guarded
 *      UPDATE ... WHERE current_quantity + :qty <= max_capacity
 *      (LocatorRepository#tryReserveCapacity). 0 rows updated ->
 *      CapacityExceededException, and the whole transaction rolls back
 *      (including step 1) since this method is @Transactional.
 *   3. Inserts an inventory_transactions row (immutable movement record).
 *   4. Atomically upserts onhand via INSERT ... ON CONFLICT (item_id,
 *      locator_id) DO UPDATE SET quantity = quantity + EXCLUDED.quantity
 *      (OnhandRepository#upsertIncrement).
 *
 * Steps 1 and 2 are both guarded, single-row UPDATEs - Postgres serializes
 * concurrent writers on the same row via its row lock, so two put-away scans
 * racing against the same locator (or the same receipt line) can never both
 * succeed if only one has room/quantity remaining, and neither can lose the
 * other's increment.
 */
@Service
@RequiredArgsConstructor
public class PutAwayService {

    private final ItemRepository itemRepository;
    private final ReceiptLineRepository receiptLineRepository;
    private final LocatorRepository locatorRepository;
    private final OnhandRepository onhandRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final AuditService auditService;

    @Transactional
    @PreAuthorize("hasAuthority('PUTAWAY_EXECUTE')")
    public PutAwayResponse putAway(PutAwayRequest request) {
        Item item = itemRepository.findByBarcode(request.itemBarcode())
                .orElseThrow(() -> new ResourceNotFoundException("No item found for barcode: " + request.itemBarcode()));

        ReceiptLine receiptLine = receiptLineRepository.findById(request.receiptLineId())
                .orElseThrow(() -> new ResourceNotFoundException("Receipt line not found: " + request.receiptLineId()));
        if (!receiptLine.getItem().getId().equals(item.getId())) {
            throw new IllegalArgumentException("Scanned item " + request.itemBarcode()
                    + " does not match receipt line " + request.receiptLineId());
        }

        Locator locator = locatorRepository.findBySubinventoryIdAndCode(request.subinventoryId(), request.locatorCode())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No locator " + request.locatorCode() + " in subinventory " + request.subinventoryId()));

        // Step 1: guard against putting away more than was received.
        int putAwayUpdated = receiptLineRepository.tryIncrementPutAway(receiptLine.getId(), request.quantity());
        if (putAwayUpdated == 0) {
            throw new OverPutAwayException(
                    "Putting away " + request.quantity() + " on receipt line " + receiptLine.getId()
                            + " would exceed the received quantity of " + receiptLine.getQuantityReceived());
        }

        // Step 2: THE capacity guard.
        int capacityUpdated = locatorRepository.tryReserveCapacity(locator.getId(), request.quantity());
        if (capacityUpdated == 0) {
            throw new CapacityExceededException(
                    "Locator " + locator.getCode() + " does not have room for " + request.quantity()
                            + " more units (max capacity " + locator.getMaxCapacity() + ")");
        }

        // Step 3: immutable movement audit trail.
        InventoryTransaction txn = new InventoryTransaction();
        txn.setItem(item);
        txn.setWarehouse(locator.getSubinventory().getWarehouse());
        txn.setLocator(locator);
        txn.setTransactionType(InventoryTransactionType.PUTAWAY);
        txn.setQuantity(request.quantity());
        txn.setSourceType("RECEIPT_LINE");
        txn.setSourceId(receiptLine.getId());
        inventoryTransactionRepository.save(txn);

        // Step 4: atomic on-hand upsert.
        onhandRepository.upsertIncrement(item.getId(), locator.getId(), request.quantity());

        // Refresh managed copies for the response (the guarded UPDATEs above
        // ran as native/JPQL bulk updates and cleared the persistence
        // context, so re-fetch rather than trust stale in-memory fields).
        Locator refreshedLocator = locatorRepository.findById(locator.getId()).orElseThrow();
        Onhand onhand = onhandRepository.findByItemIdAndLocatorId(item.getId(), locator.getId()).orElseThrow();
        ReceiptLine refreshedLine = receiptLineRepository.findById(receiptLine.getId()).orElseThrow();
        if (refreshedLine.getQuantityPutAway().compareTo(refreshedLine.getQuantityReceived()) >= 0) {
            refreshedLine.setLineStatus("PUT_AWAY");
        } else {
            refreshedLine.setLineStatus("PARTIALLY_PUT_AWAY");
        }

        auditService.record("onhand", onhand.getId(), AuditAction.PUTAWAY_EXECUTED,
                null, "item=" + item.getSku() + " locator=" + locator.getCode() + " qty=" + request.quantity());

        return new PutAwayResponse(item.getId(), item.getSku(), locator.getId(), locator.getCode(),
                refreshedLine.getQuantityPutAway(), onhand.getQuantity(),
                refreshedLocator.getCurrentQuantity(), refreshedLocator.getMaxCapacity());
    }
}
