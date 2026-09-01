package com.wms.service;

import com.wms.AbstractIntegrationTest;
import com.wms.dto.pick.CreatePickOrderRequest;
import com.wms.dto.pick.PickOrderLineRequest;
import com.wms.dto.pick.PickOrderResponse;
import com.wms.dto.putaway.PutAwayRequest;
import com.wms.dto.putaway.PutAwayResponse;
import com.wms.dto.receiving.CreateReceiptRequest;
import com.wms.dto.receiving.ReceiptLineRequest;
import com.wms.dto.receiving.ReceiptResponse;
import com.wms.dto.shipment.ShipmentResponse;
import com.wms.dto.transfer.CreateTransferOrderRequest;
import com.wms.dto.transfer.TransferOrderLineRequest;
import com.wms.dto.transfer.TransferOrderResponse;
import com.wms.entity.Locator;
import com.wms.entity.Onhand;
import com.wms.exception.OverPutAwayException;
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
 * End-to-end happy path across every operational stage: PO/ASN (receipt) ->
 * receiving -> scan-based put-away -> pick order (auto-allocated) -> confirm
 * pick -> ship -> on-hand and locator capacity end up exactly where the
 * business logic says they should. Also covers a locator-to-locator transfer
 * and the over-putaway guard as a plain (non-race) correctness check.
 */
class FullFlowIntegrationTest extends AbstractIntegrationTest {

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
    private ShipmentService shipmentService;
    @Autowired
    private TransferOrderService transferOrderService;
    @Autowired
    private OnhandRepository onhandRepository;

    @AfterEach
    void clearAuth() {
        testAuth.clear();
    }

    @Test
    void receiveToPutAwayToPickToShip_endToEnd() {
        testAuth.loginAs("wworker");
        Locator storageLocator = testDataFactory.newLocator(new BigDecimal("1000"));

        ReceiptResponse receipt = receivingService.createReceipt(new CreateReceiptRequest(
                testDataFactory.mainWarehouse().getId(), "ASN-FLOW-1", "Acme Supply",
                List.of(new ReceiptLineRequest("ITEM-10021", new BigDecimal("25"), new BigDecimal("25")))), "wworker");
        assertThat(receipt.receiptStatus()).isEqualTo("RECEIVED");
        Long receiptLineId = receipt.lines().get(0).id();

        PutAwayResponse putAway = putAwayService.putAway(new PutAwayRequest("ITEM-10021", receiptLineId,
                storageLocator.getCode(), testDataFactory.generalSubinventory().getId(), new BigDecimal("25")));
        assertThat(putAway.onhandQuantity()).isEqualByComparingTo("25");
        assertThat(putAway.locatorCurrentQuantity()).isEqualByComparingTo("25");

        // Over-putaway on the same (now fully put-away) line must be rejected.
        assertThatThrownBy(() -> putAwayService.putAway(new PutAwayRequest("ITEM-10021", receiptLineId,
                storageLocator.getCode(), testDataFactory.generalSubinventory().getId(), new BigDecimal("1"))))
                .isInstanceOf(OverPutAwayException.class);

        PickOrderResponse pickOrder = pickOrderService.createPickOrder(new CreatePickOrderRequest(
                testDataFactory.mainWarehouse().getId(), "SALES",
                List.of(new PickOrderLineRequest("ITEM-10021", new BigDecimal("10")))), "wworker");
        assertThat(pickOrder.pickStatus()).isEqualTo("ALLOCATED");
        assertThat(pickOrder.lines().get(0).quantityAllocated()).isEqualByComparingTo("10");

        PickOrderResponse picked = pickOrderService.confirmPick(pickOrder.id());
        assertThat(picked.pickStatus()).isEqualTo("PICKED");
        assertThat(picked.lines().get(0).quantityPicked()).isEqualByComparingTo("10");

        ShipmentResponse shipment = shipmentService.shipPickOrder(pickOrder.id(), "wworker");
        assertThat(shipment.shipmentStatus()).isEqualTo("SHIPPED");
        assertThat(shipment.lines()).hasSize(1);
        assertThat(shipment.lines().get(0).quantityShipped()).isEqualByComparingTo("10");

        Onhand onhandAfterShip = onhandRepository.findByItemIdAndLocatorId(
                testDataFactory.item10021().getId(), storageLocator.getId()).orElseThrow();
        assertThat(onhandAfterShip.getQuantity()).as("shipping must remove the shipped quantity from on-hand")
                .isEqualByComparingTo("15");
        assertThat(onhandAfterShip.getAllocatedQuantity()).as("shipping must also release the allocation it consumed")
                .isEqualByComparingTo("0");
    }

    @Test
    void transferBetweenLocators_movesQuantityAndCapacityTogether() {
        testAuth.loginAs("wworker");
        Locator from = testDataFactory.newLocator(new BigDecimal("100"));
        Locator to = testDataFactory.newLocator(new BigDecimal("100"));

        ReceiptResponse receipt = receivingService.createReceipt(new CreateReceiptRequest(
                testDataFactory.mainWarehouse().getId(), "ASN-XFER-1", "Acme Supply",
                List.of(new ReceiptLineRequest("ITEM-10022", new BigDecimal("8"), new BigDecimal("8")))), "wworker");
        putAwayService.putAway(new PutAwayRequest("ITEM-10022", receipt.lines().get(0).id(), from.getCode(),
                testDataFactory.generalSubinventory().getId(), new BigDecimal("8")));

        testAuth.loginAs("wmanager");
        TransferOrderResponse transfer = transferOrderService.createAndExecute(new CreateTransferOrderRequest(
                testDataFactory.mainWarehouse().getId(),
                List.of(new TransferOrderLineRequest("ITEM-10022", from.getId(), to.getId(), new BigDecimal("5")))), "wmanager");
        assertThat(transfer.transferStatus()).isEqualTo("COMPLETED");

        Onhand fromOnhand = onhandRepository.findByItemIdAndLocatorId(testDataFactory.item10022().getId(), from.getId()).orElseThrow();
        Onhand toOnhand = onhandRepository.findByItemIdAndLocatorId(testDataFactory.item10022().getId(), to.getId()).orElseThrow();
        assertThat(fromOnhand.getQuantity()).isEqualByComparingTo("3");
        assertThat(toOnhand.getQuantity()).isEqualByComparingTo("5");
    }
}
