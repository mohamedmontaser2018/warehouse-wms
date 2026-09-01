package com.wms.service;

import com.wms.AbstractIntegrationTest;
import com.wms.dto.pick.CreatePickOrderRequest;
import com.wms.dto.pick.PickOrderLineRequest;
import com.wms.dto.pick.PickOrderResponse;
import com.wms.dto.putaway.PutAwayRequest;
import com.wms.dto.receiving.CreateReceiptRequest;
import com.wms.dto.receiving.ReceiptLineRequest;
import com.wms.dto.receiving.ReceiptResponse;
import com.wms.entity.Locator;
import com.wms.entity.Onhand;
import com.wms.repository.OnhandRepository;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * THE CENTERPIECE #2: pick-order allocation without double-picking.
 *
 * Ten units of ITEM-10021 are on hand at one locator. Two pick orders are
 * created concurrently, each requesting 6 units of that same item (6 + 6 =
 * 12 > 10 available) - via two independent threads/transactions racing
 * against the same guarded UPDATE (OnhandRepository#tryAllocate). Whichever
 * transaction's guarded UPDATE commits first reserves up to 6 (limited by
 * what's left); the second's guard re-evaluates against the post-commit
 * value and can only take what remains - so the total ever allocated across
 * both pick orders can never exceed the 10 units that physically exist, no
 * matter how the race resolves (full+full-would-overshoot-so-partial,
 * full+partial, or partial+partial after ties).
 */
class PickAllocationConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    private TestDataFactory testDataFactory;
    @Autowired
    private ReceivingService receivingService;
    @Autowired
    private PutAwayService putAwayService;
    @Autowired
    private PickOrderService pickOrderService;
    @Autowired
    private OnhandRepository onhandRepository;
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
    void concurrentPickOrders_neverAllocateMoreThanOnHand_totalAllocatedExactlyMatchesAvailable() throws Exception {
        loginAs("wworker");
        // A dedicated, freshly-minted item (not one of the shared seeded
        // items) so this test's "exactly 10 units exist system-wide"
        // assumption can't be polluted by on-hand that OTHER test classes
        // leave behind for a shared item in this same, non-rolled-back
        // database - pick allocation deliberately searches across every
        // locator in the warehouse for an item, by design.
        var item = testDataFactory.newItem();
        Locator locator = testDataFactory.newLocator(new BigDecimal("1000"));

        ReceiptResponse receipt = receivingService.createReceipt(new CreateReceiptRequest(
                testDataFactory.mainWarehouse().getId(), "ASN-PICK-CONC", "Acme Supply",
                List.of(new ReceiptLineRequest(item.getBarcode(), new BigDecimal("10"), new BigDecimal("10")))), "wworker");
        putAwayService.putAway(new PutAwayRequest(item.getBarcode(), receipt.lines().get(0).id(), locator.getCode(),
                testDataFactory.generalSubinventory().getId(), new BigDecimal("10")));
        SecurityContextHolder.clearContext();

        Long warehouseId = testDataFactory.mainWarehouse().getId();
        int threadCount = 2;
        BigDecimal qtyEach = new BigDecimal("6"); // 6 + 6 = 12 > 10 on hand
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch goLatch = new CountDownLatch(1);
        List<AtomicReference<PickOrderResponse>> results = List.of(new AtomicReference<>(), new AtomicReference<>());

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                loginAs("wworker");
                try {
                    readyLatch.countDown();
                    goLatch.await(10, TimeUnit.SECONDS);
                    PickOrderResponse response = pickOrderService.createPickOrder(new CreatePickOrderRequest(
                            warehouseId, "SALES", List.of(new PickOrderLineRequest(item.getBarcode(), qtyEach))), "wworker");
                    results.get(idx).set(response);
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

        BigDecimal totalAllocated = results.stream()
                .map(AtomicReference::get)
                .filter(r -> r != null)
                .map(r -> r.lines().get(0).quantityAllocated())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(totalAllocated)
                .as("total allocated across both racing pick orders must exactly equal the 10 units on hand - never more")
                .isEqualByComparingTo("10");

        Onhand onhand = onhandRepository.findByItemIdAndLocatorId(item.getId(), locator.getId()).orElseThrow();
        assertThat(onhand.getAllocatedQuantity())
                .as("onhand.allocated_quantity must never exceed onhand.quantity, ever, under the race")
                .isLessThanOrEqualTo(onhand.getQuantity());
        assertThat(onhand.getAllocatedQuantity()).isEqualByComparingTo("10");
    }
}
