package com.wms.service;

import com.wms.audit.AuditAction;
import com.wms.audit.AuditService;
import com.wms.dto.transfer.CreateTransferOrderRequest;
import com.wms.dto.transfer.TransferOrderLineRequest;
import com.wms.dto.transfer.TransferOrderResponse;
import com.wms.entity.InventoryTransaction;
import com.wms.entity.InventoryTransactionType;
import com.wms.entity.Item;
import com.wms.entity.Locator;
import com.wms.entity.Onhand;
import com.wms.entity.TransferOrder;
import com.wms.entity.TransferOrderLine;
import com.wms.entity.User;
import com.wms.entity.Warehouse;
import com.wms.exception.CapacityExceededException;
import com.wms.exception.InsufficientStockException;
import com.wms.exception.ResourceNotFoundException;
import com.wms.mapper.TransferOrderMapper;
import com.wms.repository.InventoryTransactionRepository;
import com.wms.repository.ItemRepository;
import com.wms.repository.LocatorRepository;
import com.wms.repository.OnhandRepository;
import com.wms.repository.TransferOrderLineRepository;
import com.wms.repository.TransferOrderRepository;
import com.wms.repository.UserRepository;
import com.wms.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Locator-to-locator transfers. A lighter-weight workflow than put-away/pick
 * (single-step create-and-execute rather than a multi-stage document), but
 * reuses the same guarded-update primitives: capacity is released on the
 * source locator and re-reserved on the destination via
 * LocatorRepository#tryReserveCapacity/#releaseCapacity, and the physical
 * quantity move uses OnhandRepository#tryDecrementAvailable +
 * #upsertIncrement.
 */
@Service
@RequiredArgsConstructor
public class TransferOrderService {

    private final TransferOrderRepository transferOrderRepository;
    private final TransferOrderLineRepository transferOrderLineRepository;
    private final WarehouseRepository warehouseRepository;
    private final ItemRepository itemRepository;
    private final LocatorRepository locatorRepository;
    private final OnhandRepository onhandRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final UserRepository userRepository;
    private final TransferOrderMapper transferOrderMapper;
    private final AuditService auditService;

    @Transactional
    @PreAuthorize("hasAuthority('TRANSFER_CREATE')")
    public TransferOrderResponse createAndExecute(CreateTransferOrderRequest request, String requestedByUsername) {
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + request.warehouseId()));
        User requestedBy = userRepository.findByUsername(requestedByUsername).orElse(null);

        TransferOrder order = new TransferOrder();
        order.setWarehouse(warehouse);
        order.setRequestedBy(requestedBy);
        order.setTransferNumber("XFER-PENDING-" + System.nanoTime());
        transferOrderRepository.saveAndFlush(order);
        order.setTransferNumber(formatNumber("XFER", order.getId()));

        for (TransferOrderLineRequest lineReq : request.lines()) {
            executeLine(order, lineReq);
        }

        // executeLine's guarded/native calls (tryDecrementAvailable,
        // releaseCapacity, tryReserveCapacity) clear the persistence context
        // on every call, detaching `order` - re-fetch a fresh, managed
        // instance before setting the final status (see the same pattern,
        // and why it's needed, in CycleCountService#postCycleCount).
        TransferOrder freshOrder = transferOrderRepository.findById(order.getId()).orElseThrow();
        freshOrder.setTransferStatus("COMPLETED");

        auditService.record("transfer_orders", freshOrder.getId(), AuditAction.TRANSFER_EXECUTED, null, freshOrder.getTransferNumber());

        TransferOrder reloaded = transferOrderRepository.findById(order.getId()).orElseThrow();
        return transferOrderMapper.toResponse(reloaded);
    }

    private void executeLine(TransferOrder order, TransferOrderLineRequest lineReq) {
        Item item = itemRepository.findByBarcode(lineReq.itemBarcode())
                .orElseThrow(() -> new ResourceNotFoundException("No item found for barcode: " + lineReq.itemBarcode()));
        Locator from = locatorRepository.findById(lineReq.fromLocatorId())
                .orElseThrow(() -> new ResourceNotFoundException("Locator not found: " + lineReq.fromLocatorId()));
        Locator to = locatorRepository.findById(lineReq.toLocatorId())
                .orElseThrow(() -> new ResourceNotFoundException("Locator not found: " + lineReq.toLocatorId()));

        Onhand sourceOnhand = onhandRepository.findByItemIdAndLocatorId(item.getId(), from.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No on-hand for item " + item.getSku() + " at locator " + from.getCode()));

        int decremented = onhandRepository.tryDecrementAvailable(sourceOnhand.getId(), lineReq.quantity());
        if (decremented == 0) {
            throw new InsufficientStockException(
                    "Not enough unallocated on-hand for item " + item.getSku() + " at locator " + from.getCode()
                            + " to transfer " + lineReq.quantity());
        }

        int released = locatorRepository.releaseCapacity(from.getId(), lineReq.quantity());
        if (released == 0) {
            throw new IllegalStateException("Locator " + from.getCode() + " capacity accounting is inconsistent");
        }

        int reserved = locatorRepository.tryReserveCapacity(to.getId(), lineReq.quantity());
        if (reserved == 0) {
            throw new CapacityExceededException(
                    "Locator " + to.getCode() + " does not have room for " + lineReq.quantity() + " more units");
        }

        onhandRepository.upsertIncrement(item.getId(), to.getId(), lineReq.quantity());

        TransferOrderLine line = new TransferOrderLine();
        line.setTransferOrder(order);
        line.setItem(item);
        line.setFromLocator(from);
        line.setToLocator(to);
        line.setQuantity(lineReq.quantity());
        line.setLineStatus("COMPLETED");
        transferOrderLineRepository.saveAndFlush(line);
        order.getLines().add(line);

        InventoryTransaction outTxn = new InventoryTransaction();
        outTxn.setItem(item);
        outTxn.setWarehouse(order.getWarehouse());
        outTxn.setLocator(from);
        outTxn.setTransactionType(InventoryTransactionType.TRANSFER_OUT);
        outTxn.setQuantity(lineReq.quantity().negate());
        outTxn.setSourceType("TRANSFER_ORDER_LINE");
        outTxn.setSourceId(line.getId());
        inventoryTransactionRepository.save(outTxn);

        InventoryTransaction inTxn = new InventoryTransaction();
        inTxn.setItem(item);
        inTxn.setWarehouse(order.getWarehouse());
        inTxn.setLocator(to);
        inTxn.setTransactionType(InventoryTransactionType.TRANSFER_IN);
        inTxn.setQuantity(lineReq.quantity());
        inTxn.setSourceType("TRANSFER_ORDER_LINE");
        inTxn.setSourceId(line.getId());
        inventoryTransactionRepository.save(inTxn);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('TRANSFER_VIEW')")
    public TransferOrderResponse getTransferOrder(Long id) {
        return transferOrderMapper.toResponse(transferOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer order not found: " + id)));
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
