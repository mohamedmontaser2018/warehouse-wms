package com.wms.dto.cyclecount;

import com.wms.validation.AtLeastOneLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateCycleCountRequest(@NotNull Long warehouseId,
                                       @Valid @AtLeastOneLine List<CycleCountLineRequest> lines) {
}
