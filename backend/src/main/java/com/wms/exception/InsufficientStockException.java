package com.wms.exception;

/** Thrown when there is not enough available (unallocated) on-hand to satisfy a request. */
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) {
        super(message);
    }
}
