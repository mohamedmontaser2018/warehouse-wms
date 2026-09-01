package com.wms.dto.receiving;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ReceiptLineRequest(@NotBlank String itemBarcode,
                                  BigDecimal quantityExpected,
                                  @NotNull @Positive BigDecimal quantityReceived) {
}
