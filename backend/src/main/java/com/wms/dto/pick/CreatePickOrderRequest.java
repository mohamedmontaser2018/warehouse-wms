package com.wms.dto.pick;

import com.wms.validation.AtLeastOneLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreatePickOrderRequest(@NotNull Long warehouseId,
                                      String orderType,
                                      @Valid @AtLeastOneLine List<PickOrderLineRequest> lines) {
}
