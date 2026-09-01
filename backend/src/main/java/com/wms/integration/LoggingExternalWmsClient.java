package com.wms.integration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingExternalWmsClient implements ExternalWmsClient {

    @Override
    public void pushReceiptPosted(Long receiptId, String receiptNumber) {
        log.info("[integration] would push RECEIPT_POSTED id={} number={} to external system", receiptId, receiptNumber);
    }

    @Override
    public void pushShipmentShipped(Long shipmentId, String shipmentNumber) {
        log.info("[integration] would push SHIPMENT_SHIPPED id={} number={} to external system", shipmentId, shipmentNumber);
    }

    @Override
    public void pushCycleCountPosted(Long cycleCountId, String cycleCountNumber) {
        log.info("[integration] would push CYCLE_COUNT_POSTED id={} number={} to external system", cycleCountId, cycleCountNumber);
    }
}
