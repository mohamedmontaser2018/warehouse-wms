package com.wms.exception;

/** Thrown when a put-away scan would put away more than a receipt line actually received. */
public class OverPutAwayException extends RuntimeException {
    public OverPutAwayException(String message) {
        super(message);
    }
}
