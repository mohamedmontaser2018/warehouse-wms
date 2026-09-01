package com.wms.dto.cyclecount;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CycleCountLineRequest(@NotBlank String itemBarcode, @NotNull Long locatorId) {
}
