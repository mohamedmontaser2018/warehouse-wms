package com.wms.dto.transfer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record TransferOrderLineRequest(@NotBlank String itemBarcode, @NotNull Long fromLocatorId,
                                        @NotNull Long toLocatorId, @NotNull @Positive BigDecimal quantity) {
}
