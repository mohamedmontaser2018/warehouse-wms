package com.wms.exception;

/** Thrown when a put-away scan would push a locator's on-hand total past its max_capacity. */
public class CapacityExceededException extends RuntimeException {
    public CapacityExceededException(String message) {
        super(message);
    }
}
