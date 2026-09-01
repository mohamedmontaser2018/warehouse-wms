package com.wms.dto.pick;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PickOrderLineRequest(@NotBlank String itemBarcode, @NotNull @Positive BigDecimal quantityRequested) {
}
