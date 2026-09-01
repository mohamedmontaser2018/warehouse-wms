package com.wms.entity;

public enum InventoryTransactionType {
    RECEIPT,
    PUTAWAY,
    PICK_ALLOCATION,
    PICK_DEALLOCATION,
    SHIP,
    TRANSFER_OUT,
    TRANSFER_IN,
    CYCLE_COUNT_ADJUSTMENT
}
