package com.wms.service;

import com.wms.AbstractIntegrationTest;
import com.wms.dto.cyclecount.CountEntryRequest;
import com.wms.dto.cyclecount.CreateCycleCountRequest;
import com.wms.dto.cyclecount.CycleCountLineRequest;
import com.wms.dto.cyclecount.CycleCountResponse;
import com.wms.dto.pick.CreatePickOrderRequest;
import com.wms.dto.pick.PickOrderLineRequest;
import com.wms.dto.putaway.PutAwayRequest;
import com.wms.dto.receiving.CreateReceiptRequest;
import com.wms.dto.receiving.ReceiptLineRequest;
import com.wms.dto.receiving.ReceiptResponse;
import com.wms.entity.AuditLog;
import com.wms.entity.InventoryTransaction;
import com.wms.entity.InventoryTransactionType;
import com.wms.entity.Locator;
import com.wms.entity.Onhand;
import com.wms.exception.InvalidStateTransitionException;
import com.wms.repository.AuditLogRepository;
import com.wms.repository.InventoryTransactionRepository;
import com.wms.repository.OnhandRepository;
import com.wms.support.TestAuth;
import com.wms.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * THE CENTERPIECE #3: cycle count reconciliation.
 *
 * A physical count reveals a variance (counted 12 vs. system on-hand 15).
 * Posting the count must correct on-hand to exactly the counted value and
 * write a real, queryable inventory_transactions row explaining the
 * adjustment (type=CYCLE_COUNT_ADJUSTMENT, old/new quantity), plus an
 * audit_logs entry for the posting action itself.
 */
class CycleCountReconciliationTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private TestAuth testAuth;
    @Autowired
    private ReceivingService receivingService;
    @Autowired
    private PutAwayService putAwayService;
    @Autowired
    private PickOrderService pickOrderService;
    @Autowired
    private CycleCountService cycleCountService;
    @Autowired
    private OnhandRepository onhandRepository;
    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;
    @Autowired
    private AuditLogRepository auditLogRepository;

    @AfterEach
    void clearAuth() {
        testAuth.clear();
    }

    @Test
    void postingAVariance_correctsOnhandExactly_andWritesAQueryableAuditTrail() {
        testAuth.loginAs("wworker");
        Locator locator = testDataFactory.newLocator(new BigDecimal("1000"));
        ReceiptResponse receipt = receivingService.createReceipt(new CreateReceiptRequest(
                testDataFactory.mainWarehouse().getId(), "ASN-CC-1", "Acme Supply",
                List.of(new ReceiptLineRequest("ITEM-10021", new BigDecimal("15"), new BigDecimal("15")))), "wworker");
        putAwayService.putAway(new PutAwayRequest("ITEM-10021", receipt.lines().get(0).id(), locator.getCode(),
                testDataFactory.generalSubinventory().getId(), new BigDecimal("15")));

        Onhand before = onhandRepository.findByItemIdAndLocatorId(testDataFactory.item10021().getId(), locator.getId()).orElseThrow();
        assertThat(before.getQuantity()).isEqualByComparingTo("15");

        testAuth.loginAs("wmanager");
        CycleCountResponse cycleCount = cycleCountService.createCycleCount(new CreateCycleCountRequest(
                testDataFactory.mainWarehouse().getId(),
                List.of(new CycleCountLineRequest("ITEM-10021", locator.getId()))), "wmanager");
        assertThat(cycleCount.lines().get(0).systemQuantity()).as("system_quantity must snapshot the on-hand at count-creation time")
                .isEqualByComparingTo("15");

        testAuth.loginAs("wworker");
        Long lineId = cycleCount.lines().get(0).id();
        CycleCountResponse counted = cycleCountService.enterCount(cycleCount.id(), lineId, new CountEntryRequest(new BigDecimal("12")));
        assertThat(counted.lines().get(0).variance()).isEqualByComparingTo("-3");

        testAuth.loginAs("wmanager");
        CycleCountResponse posted = cycleCountService.postCycleCount(cycleCount.id(), "wmanager");
        assertThat(posted.countStatus()).isEqualTo("POSTED");
        assertThat(posted.lines().get(0).lineStatus()).isEqualTo("POSTED");

        Onhand after = onhandRepository.findByItemIdAndLocatorId(testDataFactory.item10021().getId(), locator.getId()).orElseThrow();
        assertThat(after.getQuantity()).as("on-hand must be corrected to exactly the counted quantity").isEqualByComparingTo("12");

        List<InventoryTransaction> txns = inventoryTransactionRepository.findBySourceTypeAndSourceId("CYCLE_COUNT_LINE", lineId);
        assertThat(txns).hasSize(1);
        InventoryTransaction txn = txns.get(0);
        assertThat(txn.getTransactionType()).isEqualTo(InventoryTransactionType.CYCLE_COUNT_ADJUSTMENT);
        assertThat(txn.getOldQuantity()).isEqualByComparingTo("15");
        assertThat(txn.getNewQuantity()).isEqualByComparingTo("12");
        assertThat(txn.getQuantity()).isEqualByComparingTo("-3");

        List<AuditLog> auditEntries = auditLogRepository.findByEntityAndEntityIdOrderByCreatedAtAsc("cycle_counts", cycleCount.id());
        assertThat(auditEntries).as("posting must leave a queryable audit trail").isNotEmpty();
        assertThat(auditEntries).anyMatch(a -> "CYCLE_COUNT_POSTED".equals(a.getAction()));
    }

    @Test
    void postingBeforeAllLinesAreCounted_isRejected() {
        testAuth.loginAs("wworker");
        Locator locator = testDataFactory.newLocator(new BigDecimal("1000"));
        testAuth.loginAs("wmanager");
        CycleCountResponse cycleCount = cycleCountService.createCycleCount(new CreateCycleCountRequest(
                testDataFactory.mainWarehouse().getId(),
                List.of(new CycleCountLineRequest("ITEM-10021", locator.getId()))), "wmanager");

        assertThatThrownBy(() -> cycleCountService.postCycleCount(cycleCount.id(), "wmanager"))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    /**
     * Regression test for a real bug found via the curl smoke test: posting
     * a counted quantity BELOW what's already allocated to an open pick
     * order used to fall through to the database's
     * chk_onhand_not_overallocated CHECK constraint, surfacing as an opaque,
     * uncaught DataIntegrityViolationException instead of a clean rejection.
     * postLine must now guard this itself and reject with a clear message
     * before ever issuing the guarded UPDATE.
     */
    @Test
    void postingAVarianceBelowAlreadyAllocatedQuantity_isCleanlyRejected_notARawConstraintViolation() {
        testAuth.loginAs("wworker");
        var item = testDataFactory.newItem();
        Locator locator = testDataFactory.newLocator(new BigDecimal("1000"));
        ReceiptResponse receipt = receivingService.createReceipt(new CreateReceiptRequest(
                testDataFactory.mainWarehouse().getId(), "ASN-CC-2", "Acme Supply",
                List.of(new ReceiptLineRequest(item.getBarcode(), new BigDecimal("10"), new BigDecimal("10")))), "wworker");
        putAwayService.putAway(new PutAwayRequest(item.getBarcode(), receipt.lines().get(0).id(), locator.getCode(),
                testDataFactory.generalSubinventory().getId(), new BigDecimal("10")));

        // Allocate 8 of the 10 units to an open pick order - allocated_quantity becomes 8.
        pickOrderService.createPickOrder(new CreatePickOrderRequest(testDataFactory.mainWarehouse().getId(), "SALES",
                List.of(new PickOrderLineRequest(item.getBarcode(), new BigDecimal("8")))), "wworker");
        Onhand withAllocation = onhandRepository.findByItemIdAndLocatorId(item.getId(), locator.getId()).orElseThrow();
        assertThat(withAllocation.getAllocatedQuantity()).isEqualByComparingTo("8");

        testAuth.loginAs("wmanager");
        CycleCountResponse cycleCount = cycleCountService.createCycleCount(new CreateCycleCountRequest(
                testDataFactory.mainWarehouse().getId(),
                List.of(new CycleCountLineRequest(item.getBarcode(), locator.getId()))), "wmanager");
        Long lineId = cycleCount.lines().get(0).id();

        testAuth.loginAs("wworker");
        // Count 5 - below the 8 already allocated. Posting this must be rejected cleanly.
        cycleCountService.enterCount(cycleCount.id(), lineId, new CountEntryRequest(new BigDecimal("5")));

        testAuth.loginAs("wmanager");
        assertThatThrownBy(() -> cycleCountService.postCycleCount(cycleCount.id(), "wmanager"))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("already allocated");

        // On-hand must be untouched - the rejected post must not have partially applied.
        Onhand afterRejectedPost = onhandRepository.findByItemIdAndLocatorId(item.getId(), locator.getId()).orElseThrow();
        assertThat(afterRejectedPost.getQuantity()).isEqualByComparingTo("10");
        assertThat(afterRejectedPost.getAllocatedQuantity()).isEqualByComparingTo("8");
    }
}
