package com.wms.service;

import com.wms.audit.AuditAction;
import com.wms.audit.AuditService;
import com.wms.dto.pick.CreatePickOrderRequest;
import com.wms.dto.pick.PickOrderLineRequest;
import com.wms.dto.pick.PickOrderResponse;
import com.wms.entity.Item;
import com.wms.entity.Onhand;
import com.wms.entity.PickOrder;
import com.wms.entity.PickOrderLine;
import com.wms.entity.PickOrderLineAllocation;
import com.wms.entity.User;
import com.wms.entity.Warehouse;
import com.wms.exception.ResourceNotFoundException;
import com.wms.mapper.PickOrderMapper;
import com.wms.repository.ItemRepository;
import com.wms.repository.OnhandRepository;
import com.wms.repository.PickOrderLineAllocationRepository;
import com.wms.repository.PickOrderLineRepository;
import com.wms.repository.PickOrderRepository;
import com.wms.repository.UserRepository;
import com.wms.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * THE CENTERPIECE #2: pick-order allocation without double-picking.
 *
 * Creating a pick order line immediately tries to allocate (reserve) on-hand
 * quantity for it, one candidate locator at a time (richest available
 * quantity first), via {@link OnhandRepository#tryAllocate} - a guarded
 * UPDATE ... WHERE quantity - allocated_quantity >= :qty. That WHERE clause
 * is re-evaluated against whatever is currently committed for that exact
 * on-hand row, so two concurrent pick orders racing for the same item can
 * never together allocate more than physically exists: Postgres row-locks
 * the first UPDATE to touch a given on-hand row; the second blocks until the
 * first commits, then re-checks the guard against the post-commit value.
 * If no single locator has enough, the request is satisfied by splitting
 * across multiple locators (recorded as multiple PickOrderLineAllocation
 * rows) - a line can end up PARTIALLY_ALLOCATED if on-hand runs out
 * mid-request, but the sum of everything allocated can never exceed on-hand,
 * ever, even under a hostile race.
 */
@Service
@RequiredArgsConstructor
public class PickOrderService {

    private final PickOrderRepository pickOrderRepository;
    private final PickOrderLineRepository pickOrderLineRepository;
    private final PickOrderLineAllocationRepository allocationRepository;
    private final OnhandRepository onhandRepository;
    private final WarehouseRepository warehouseRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final PickOrderMapper pickOrderMapper;
    private final AuditService auditService;

    @Transactional
    @PreAuthorize("hasAuthority('PICK_CREATE')")
    public PickOrderResponse createPickOrder(CreatePickOrderRequest request, String requestedByUsername) {
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + request.warehouseId()));
        User requestedBy = userRepository.findByUsername(requestedByUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + requestedByUsername));

        PickOrder pickOrder = new PickOrder();
        pickOrder.setWarehouse(warehouse);
        pickOrder.setOrderType(request.orderType() != null ? request.orderType() : "SALES");
        pickOrder.setRequestedBy(requestedBy);
        pickOrder.setPickOrderNumber("PICK-PENDING-" + System.nanoTime());
        pickOrderRepository.saveAndFlush(pickOrder);
        pickOrder.setPickOrderNumber(formatNumber("PICK", pickOrder.getId()));
        pickOrderRepository.saveAndFlush(pickOrder);

        for (PickOrderLineRequest lineReq : request.lines()) {
            PickOrderLine line = addLine(pickOrder, lineReq);
            allocateLine(line.getId());
        }

        recomputePickOrderStatus(pickOrder.getId());

        auditService.record("pick_orders", pickOrder.getId(), AuditAction.PICK_ORDER_CREATED, null, pickOrder.getPickOrderNumber());

        PickOrder reloaded = pickOrderRepository.findById(pickOrder.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Pick order vanished mid-transaction: " + pickOrder.getId()));
        return pickOrderMapper.toResponse(reloaded);
    }

    private PickOrderLine addLine(PickOrder pickOrder, PickOrderLineRequest lineReq) {
        Item item = itemRepository.findByBarcode(lineReq.itemBarcode())
                .orElseThrow(() -> new ResourceNotFoundException("No item found for barcode: " + lineReq.itemBarcode()));
        PickOrderLine line = new PickOrderLine();
        line.setPickOrder(pickOrder);
        line.setItem(item);
        line.setQuantityRequested(lineReq.quantityRequested());
        pickOrderLineRepository.saveAndFlush(line);
        pickOrder.getLines().add(line);
        return line;
    }

    /**
     * Attempts to allocate whatever remains unallocated on this line,
     * splitting across candidate locators (richest-available-first) as
     * needed. Safe to call again on a PARTIALLY_ALLOCATED line to retry once
     * more stock is on hand.
     */
    @Transactional
    @PreAuthorize("hasAuthority('PICK_ALLOCATE')")
    public void allocateLine(Long pickOrderLineId) {
        PickOrderLine line = pickOrderLineRepository.findById(pickOrderLineId)
                .orElseThrow(() -> new ResourceNotFoundException("Pick order line not found: " + pickOrderLineId));

        BigDecimal remaining = line.getQuantityRequested().subtract(line.getQuantityAllocated());
        if (remaining.signum() <= 0) {
            return;
        }

        List<Onhand> candidates = onhandRepository.findAllocationCandidates(line.getItem().getId());
        for (Onhand candidate : candidates) {
            if (remaining.signum() <= 0) {
                break;
            }

            // THE GUARD, with a bounded retry against this ONE candidate: a
            // racing allocation may have consumed some (not necessarily all)
            // of what looked available when `candidates` was read, so a
            // fixed-size attempt can fail even though a SMALLER amount is
            // still genuinely available. Each failed attempt re-reads the
            // row's current available quantity (server-side truth, not our
            // stale snapshot) and retries with whatever is left - this
            // terminates because each retry's amount is monotonically
            // bounded by a fresh read, and it's what lets a race resolve as
            // a clean split (e.g. one side gets 6, the other gets exactly
            // the 4 that's left) instead of the second side walking away
            // with nothing merely because its first guess was too big.
            BigDecimal attempt = remaining.min(candidate.getAvailableQuantity());
            Long onhandId = candidate.getId();
            boolean claimed = false;
            while (attempt.signum() > 0) {
                int allocated = onhandRepository.tryAllocate(onhandId, attempt);
                if (allocated == 1) {
                    claimed = true;
                    break;
                }
                Onhand fresh = onhandRepository.findById(onhandId).orElse(null);
                if (fresh == null) {
                    break;
                }
                attempt = remaining.min(fresh.getAvailableQuantity());
            }
            if (!claimed) {
                continue;
            }
            BigDecimal take = attempt;

            int lineUpdated = pickOrderLineRepository.tryIncrementAllocated(line.getId(), take);
            if (lineUpdated == 0) {
                // Should not happen (we only ever take up to `remaining`),
                // but if it did, release what we just reserved rather than
                // leave an orphaned allocation.
                onhandRepository.releaseAllocation(candidate.getId(), take);
                continue;
            }

            PickOrderLineAllocation allocation = new PickOrderLineAllocation();
            allocation.setPickOrderLine(line);
            allocation.setOnhand(candidate);
            allocation.setItem(line.getItem());
            allocation.setLocator(candidate.getLocator());
            allocation.setQuantity(take);
            allocationRepository.save(allocation);

            remaining = remaining.subtract(take);
        }

        PickOrderLine refreshed = pickOrderLineRepository.findById(line.getId()).orElseThrow();
        if (refreshed.getQuantityAllocated().compareTo(refreshed.getQuantityRequested()) >= 0) {
            refreshed.setLineStatus("ALLOCATED");
        } else if (refreshed.getQuantityAllocated().signum() > 0) {
            refreshed.setLineStatus("PARTIALLY_ALLOCATED");
        } else {
            refreshed.setLineStatus("PENDING");
        }

        auditService.record("pick_order_lines", refreshed.getId(), AuditAction.PICK_ALLOCATED,
                null, "allocated=" + refreshed.getQuantityAllocated() + " of " + refreshed.getQuantityRequested());
    }

    @Transactional
    @PreAuthorize("hasAuthority('PICK_EXECUTE')")
    public PickOrderResponse confirmPick(Long pickOrderId) {
        PickOrder pickOrder = pickOrderRepository.findById(pickOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pick order not found: " + pickOrderId));

        for (PickOrderLine line : pickOrderLineRepository.findByPickOrderId(pickOrderId)) {
            if (line.getQuantityAllocated().signum() > 0) {
                line.setQuantityPicked(line.getQuantityAllocated());
                line.setLineStatus("PICKED");
            }
        }

        recomputePickOrderStatus(pickOrderId);
        auditService.record("pick_orders", pickOrderId, AuditAction.PICK_PICKED, null, "picked");

        PickOrder reloaded = pickOrderRepository.findById(pickOrderId).orElseThrow();
        return pickOrderMapper.toResponse(reloaded);
    }

    private void recomputePickOrderStatus(Long pickOrderId) {
        PickOrder pickOrder = pickOrderRepository.findById(pickOrderId).orElseThrow();
        List<PickOrderLine> lines = pickOrderLineRepository.findByPickOrderId(pickOrderId);
        boolean allPicked = lines.stream().allMatch(l -> "PICKED".equals(l.getLineStatus()));
        boolean allAllocated = lines.stream().allMatch(l -> "ALLOCATED".equals(l.getLineStatus()) || "PICKED".equals(l.getLineStatus()));
        boolean anyAllocated = lines.stream().anyMatch(l -> l.getQuantityAllocated().signum() > 0);

        if (allPicked) {
            pickOrder.setPickStatus("PICKED");
        } else if (allAllocated) {
            pickOrder.setPickStatus("ALLOCATED");
        } else if (anyAllocated) {
            pickOrder.setPickStatus("PARTIALLY_ALLOCATED");
        } else {
            pickOrder.setPickStatus("CREATED");
        }
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PICK_VIEW')")
    public PickOrderResponse getPickOrder(Long id) {
        return pickOrderMapper.toResponse(pickOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pick order not found: " + id)));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('PICK_VIEW')")
    public List<PickOrderResponse> listAll() {
        return pickOrderRepository.findAll().stream().map(pickOrderMapper::toResponse).toList();
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
