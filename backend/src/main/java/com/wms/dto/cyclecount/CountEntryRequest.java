package com.wms.dto.cyclecount;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CountEntryRequest(@NotNull @PositiveOrZero BigDecimal countedQuantity) {
}
