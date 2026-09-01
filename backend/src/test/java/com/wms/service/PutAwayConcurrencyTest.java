package com.wms.service;

import com.wms.AbstractIntegrationTest;
import com.wms.dto.putaway.PutAwayRequest;
import com.wms.dto.receiving.CreateReceiptRequest;
import com.wms.dto.receiving.ReceiptLineRequest;
import com.wms.dto.receiving.ReceiptResponse;
import com.wms.entity.Locator;
import com.wms.entity.Onhand;
import com.wms.exception.CapacityExceededException;
import com.wms.repository.LocatorRepository;
import com.wms.repository.OnhandRepository;
import com.wms.repository.ReceiptLineRepository;
import com.wms.security.AppUserDetailsService;
import com.wms.security.AppUserPrincipal;
import com.wms.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * THE CENTERPIECE #1 (concurrency half): scan-driven put-away with a locator
 * capacity guard and atomic on-hand accumulation.
 *
 * Two scenarios, both run with two threads truly racing (a shared start
 * latch releases both at once, against two independent DB connections/
 * transactions):
 *
 *  1. Plenty of capacity: both 6-unit put-away scans against the SAME
 *     item/locator must both succeed and BOTH accumulate - on-hand and the
 *     locator's aggregate current_quantity must land on exactly 12, never 6
 *     (a lost update) and never double-counted.
 *
 *  2. Tight capacity (max_capacity=10): the same two 6-unit scans, which
 *     together (12) exceed capacity even though neither alone (6) would.
 *     Exactly one must win; the other must be cleanly rejected with
 *     CapacityExceededException; final current_quantity/on-hand must be
 *     exactly 6, never 12 and never 0.
 */
class PutAwayConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private ReceivingService receivingService;
    @Autowired
    private PutAwayService putAwayService;
    @Autowired
    private LocatorRepository locatorRepository;
    @Autowired
    private OnhandRepository onhandRepository;
    @Autowired
    private ReceiptLineRepository receiptLineRepository;
    @Autowired
    private AppUserDetailsService userDetailsService;

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String username) {
        AppUserPrincipal principal = (AppUserPrincipal) userDetailsService.loadUserByUsername(username);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @Test
    void concurrentPutAways_sameItemAndLocator_bothAccumulate_noLostUpdate() throws Exception {
        loginAs("wworker");
        Locator locator = testDataFactory.newLocator(new BigDecimal("1000"));
        ReceiptResponse receipt = receivingService.createReceipt(new CreateReceiptRequest(
                testDataFactory.mainWarehouse().getId(), "ASN-CONC-1", "Acme Supply",
                List.of(new ReceiptLineRequest("ITEM-10021", new BigDecimal("20"), new BigDecimal("20")))), "wworker");
        Long receiptLineId = receipt.lines().get(0).id();
        SecurityContextHolder.clearContext();

        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        runConcurrentPutAways(locator, receiptLineId, new BigDecimal("6"), succeeded, rejected);

        assertThat(succeeded.get()).as("plenty of capacity - both scans should succeed").isEqualTo(2);
        assertThat(rejected.get()).isEqualTo(0);

        Onhand onhand = onhandRepository.findByItemIdAndLocatorId(testDataFactory.item10021().getId(), locator.getId()).orElseThrow();
        assertThat(onhand.getQuantity()).as("on-hand must reflect BOTH increments, not a lost update").isEqualByComparingTo("12");

        Locator reloadedLocator = locatorRepository.findById(locator.getId()).orElseThrow();
        assertThat(reloadedLocator.getCurrentQuantity()).as("locator aggregate must also reflect both increments")
                .isEqualByComparingTo("12");
    }

    @Test
    void concurrentPutAways_tightCapacity_exactlyOneWins_otherRejected() throws Exception {
        loginAs("wworker");
        // max_capacity=10: two 6-unit scans together (12) exceed it, though neither alone (6) would.
        Locator locator = testDataFactory.newLocator(new BigDecimal("10"));
        ReceiptResponse receipt = receivingService.createReceipt(new CreateReceiptRequest(
                testDataFactory.mainWarehouse().getId(), "ASN-CONC-2", "Acme Supply",
                List.of(new ReceiptLineRequest("ITEM-10021", new BigDecimal("20"), new BigDecimal("20")))), "wworker");
        Long receiptLineId = receipt.lines().get(0).id();
        SecurityContextHolder.clearContext();

        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        runConcurrentPutAways(locator, receiptLineId, new BigDecimal("6"), succeeded, rejected);

        assertThat(succeeded.get()).as("exactly one of the two racing put-aways should fit under the capacity guard").isEqualTo(1);
        assertThat(rejected.get()).as("the other must be cleanly rejected as capacity-exceeded").isEqualTo(1);

        Onhand onhand = onhandRepository.findByItemIdAndLocatorId(testDataFactory.item10021().getId(), locator.getId()).orElseThrow();
        assertThat(onhand.getQuantity()).as("on-hand must equal exactly the one winning scan, never both, never neither")
                .isEqualByComparingTo("6");

        Locator reloadedLocator = locatorRepository.findById(locator.getId()).orElseThrow();
        assertThat(reloadedLocator.getCurrentQuantity()).isEqualByComparingTo("6");
        assertThat(reloadedLocator.getCurrentQuantity())
                .as("current_quantity must never exceed max_capacity even under the race")
                .isLessThanOrEqualTo(reloadedLocator.getMaxCapacity());
    }

    private void runConcurrentPutAways(Locator locator, Long receiptLineId, BigDecimal qtyEach,
                                        AtomicInteger succeeded, AtomicInteger rejected) throws Exception {
        int threadCount = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch goLatch = new CountDownLatch(1);

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            futures.add(pool.submit(() -> {
                loginAs("wworker");
                try {
                    readyLatch.countDown();
                    goLatch.await(10, TimeUnit.SECONDS);
                    putAwayService.putAway(new PutAwayRequest("ITEM-10021", receiptLineId, locator.getCode(),
                            testDataFactory.generalSubinventory().getId(), qtyEach));
                    succeeded.incrementAndGet();
                } catch (CapacityExceededException e) {
                    rejected.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        readyLatch.await(20, TimeUnit.SECONDS);
        goLatch.countDown();
        for (Future<?> f : futures) {
            f.get(120, TimeUnit.SECONDS);
        }
        pool.shutdown();
    }
}
