package com.wms.dto.putaway;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * What a worker's device sends after two scans: the item's barcode and the
 * destination locator's code (both scanned, not typed), plus the quantity
 * and which receipt line this is putting away (so over-putaway can be
 * guarded against what was actually received).
 */
public record PutAwayRequest(@NotBlank String itemBarcode,
                              @NotNull Long receiptLineId,
                              @NotBlank String locatorCode,
                              @NotNull Long subinventoryId,
                              @NotNull @Positive BigDecimal quantity) {
}
