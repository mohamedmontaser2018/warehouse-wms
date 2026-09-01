package com.wms.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Stand-in for a real notification channel (email/SMS/push). A production
 * deployment would swap this for an async publisher onto a queue; for this
 * project the point being demonstrated is that services call a single,
 * narrow notification seam rather than embedding channel-specific logic -
 * so a synchronous, logged implementation is honest about what it does.
 */
@Slf4j
@Service
public class NotificationService {

    public void notifyLowStock(String itemSku, String locatorCode, java.math.BigDecimal remaining) {
        log.info("[notification] LOW_STOCK item={} locator={} remaining={}", itemSku, locatorCode, remaining);
    }

    public void notifyCycleCountVariance(String cycleCountNumber, String itemSku, java.math.BigDecimal variance) {
        log.info("[notification] CYCLE_COUNT_VARIANCE cycleCount={} item={} variance={}",
                cycleCountNumber, itemSku, variance);
    }

    public void notifyShipmentShipped(String shipmentNumber) {
        log.info("[notification] SHIPMENT_SHIPPED shipment={}", shipmentNumber);
    }
}
