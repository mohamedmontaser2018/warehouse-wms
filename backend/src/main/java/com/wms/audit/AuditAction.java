package com.wms.audit;

public final class AuditAction {
    private AuditAction() {
    }

    public static final String RECEIPT_POSTED = "RECEIPT_POSTED";
    public static final String PUTAWAY_EXECUTED = "PUTAWAY_EXECUTED";
    public static final String PICK_ORDER_CREATED = "PICK_ORDER_CREATED";
    public static final String PICK_ALLOCATED = "PICK_ALLOCATED";
    public static final String PICK_PICKED = "PICK_PICKED";
    public static final String SHIPMENT_SHIPPED = "SHIPMENT_SHIPPED";
    public static final String TRANSFER_CREATED = "TRANSFER_CREATED";
    public static final String TRANSFER_EXECUTED = "TRANSFER_EXECUTED";
    public static final String CYCLE_COUNT_CREATED = "CYCLE_COUNT_CREATED";
    public static final String CYCLE_COUNT_COUNTED = "CYCLE_COUNT_COUNTED";
    public static final String CYCLE_COUNT_POSTED = "CYCLE_COUNT_POSTED";
}
