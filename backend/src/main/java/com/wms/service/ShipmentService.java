package com.wms.service;

import com.wms.audit.AuditAction;
import com.wms.audit.AuditService;
import com.wms.dto.shipment.ShipmentResponse;
import com.wms.entity.InventoryTransaction;
import com.wms.entity.InventoryTransactionType;
import com.wms.entity.PickOrder;
import com.wms.entity.PickOrderLine;
import com.wms.entity.PickOrderLineAllocation;
import com.wms.entity.Shipment;
import com.wms.entity.ShipmentLine;
import com.wms.exception.InvalidStateTransitionException;
import com.wms.exception.ResourceNotFoundException;
import com.wms.integration.ExternalWmsClient;
import com.wms.mapper.ShipmentMapper;
import com.wms.notification.NotificationService;
import com.wms.repository.InventoryTransactionRepository;
import com.wms.repository.OnhandRepository;
import com.wms.repository.PickOrderLineAllocationRepository;
import com.wms.repository.PickOrderLineRepository;
import com.wms.repository.PickOrderRepository;
import com.wms.repository.ShipmentLineRepository;
import com.wms.repository.ShipmentRepository;
import com.wms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Packing/Shipping: turns a PICKED pick order into a Shipment, physically
 * removing the picked+allocated quantity from on-hand (both quantity and
 * allocated_quantity together, guarded so neither can go negative even under
 * a concurrent cancellation).
 */
@Service
@RequiredArgsConstructor
public class ShipmentService {

    private final PickOrderRepository pickOrderRepository;
    private final PickOrderLineRepository pickOrderLineRepository;
    private final PickOrderLineAllocationRepository allocationRepository;
    private final ShipmentRepository shipmentRepository;
    private final ShipmentLineRepository shipmentLineRepository;
    private final OnhandRepository onhandRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final UserRepository userRepository;
    private final ShipmentMapper shipmentMapper;
    private final AuditService auditService;
    private final ExternalWmsClient externalWmsClient;
    private final NotificationService notificationService;

    @Transactional
    @PreAuthorize("hasAuthority('SHIPMENT_CREATE')")
    public ShipmentResponse shipPickOrder(Long pickOrderId, String shippedByUsername) {
        PickOrder pickOrder = pickOrderRepository.findById(pickOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pick order not found: " + pickOrderId));
        if (!"PICKED".equals(pickOrder.getPickStatus())) {
            throw new InvalidStateTransitionException(
                    "Pick order " + pickOrder.getPickOrderNumber() + " is not fully picked (status=" + pickOrder.getPickStatus() + ")");
        }

        Shipment shipment = new Shipment();
        shipment.setPickOrder(pickOrder);
        shipment.setWarehouse(pickOrder.getWarehouse());
        shipment.setShippedBy(userRepository.findByUsername(shippedByUsername).orElse(null));
        shipment.setShipmentNumber("SHIP-PENDING-" + System.nanoTime());
        shipmentRepository.saveAndFlush(shipment);
        shipment.setShipmentNumber(formatNumber("SHIP", shipment.getId()));
        shipmentRepository.saveAndFlush(shipment);

        Long shipmentId = shipment.getId();
        for (PickOrderLine line : pickOrderLineRepository.findByPickOrderId(pickOrderId)) {
            for (PickOrderLineAllocation allocation : allocationRepository.findByPickOrderLineId(line.getId())) {
                shipAllocation(shipmentId, line, allocation);
            }
        }

        // OnhandRepository#tryShip runs as a clearing bulk UPDATE on every
        // call above, detaching every entity loaded earlier in this method
        // (`shipment`, `pickOrder` included) - re-fetch fresh, managed
        // instances before the final status mutations (same reasoning as
        // CycleCountService#postCycleCount and TransferOrderService).
        Shipment freshShipment = shipmentRepository.findById(shipmentId).orElseThrow();
        freshShipment.setShipmentStatus("SHIPPED");
        freshShipment.setShippedAt(LocalDateTime.now());

        PickOrder freshPickOrder = pickOrderRepository.findById(pickOrderId).orElseThrow();
        freshPickOrder.setPickStatus("SHIPPED");

        auditService.record("shipments", shipmentId, AuditAction.SHIPMENT_SHIPPED, null, freshShipment.getShipmentNumber());
        externalWmsClient.pushShipmentShipped(shipmentId, freshShipment.getShipmentNumber());
        notificationService.notifyShipmentShipped(freshShipment.getShipmentNumber());

        Shipment reloaded = shipmentRepository.findById(shipmentId).orElseThrow();
        return shipmentMapper.toResponse(reloaded);
    }

    private void shipAllocation(Long shipmentId, PickOrderLine line, PickOrderLineAllocation allocation) {
        int shipped = onhandRepository.tryShip(allocation.getOnhand().getId(), allocation.getQuantity());
        if (shipped == 0) {
            throw new InvalidStateTransitionException(
                    "On-hand for item " + line.getItem().getSku() + " at locator " + allocation.getLocator().getCode()
                            + " no longer supports shipping " + allocation.getQuantity() + " units");
        }

        // Re-fetch the shipment fresh - the tryShip call just above cleared
        // the persistence context, so any reference obtained before this
        // point (including one passed in from a prior loop iteration) would
        // be detached and unsafe to hang a cascaded child off of.
        Shipment shipment = shipmentRepository.findById(shipmentId).orElseThrow();

        ShipmentLine shipmentLine = new ShipmentLine();
        shipmentLine.setShipment(shipment);
        shipmentLine.setPickOrderLine(line);
        shipmentLine.setItem(line.getItem());
        shipmentLine.setLocator(allocation.getLocator());
        shipmentLine.setQuantityShipped(allocation.getQuantity());
        shipmentLineRepository.saveAndFlush(shipmentLine);

        InventoryTransaction txn = new InventoryTransaction();
        txn.setItem(line.getItem());
        txn.setWarehouse(shipment.getWarehouse());
        txn.setLocator(allocation.getLocator());
        txn.setTransactionType(InventoryTransactionType.SHIP);
        txn.setQuantity(allocation.getQuantity().negate());
        txn.setSourceType("SHIPMENT");
        txn.setSourceId(shipmentId);
        inventoryTransactionRepository.save(txn);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('SHIPMENT_VIEW')")
    public ShipmentResponse getShipment(Long id) {
        return shipmentMapper.toResponse(shipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found: " + id)));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('SHIPMENT_VIEW')")
    public List<ShipmentResponse> listAll() {
        return shipmentRepository.findAll().stream().map(shipmentMapper::toResponse).toList();
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
