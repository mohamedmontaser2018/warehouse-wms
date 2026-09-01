package com.wms.integration;

/**
 * Seam for pushing completed operations to an external system (e.g. an ERP
 * or carrier/EDI gateway). Kept as an interface with a single logging
 * implementation registered in prod/dev/test - the point is the service
 * layer depends on this abstraction, not a concrete HTTP client, so a real
 * integration can be dropped in later without touching business logic.
 */
public interface ExternalWmsClient {
    void pushReceiptPosted(Long receiptId, String receiptNumber);

    void pushShipmentShipped(Long shipmentId, String shipmentNumber);

    void pushCycleCountPosted(Long cycleCountId, String cycleCountNumber);
}
