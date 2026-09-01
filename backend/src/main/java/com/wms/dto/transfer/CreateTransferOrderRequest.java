package com.wms.dto.transfer;

import com.wms.validation.AtLeastOneLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateTransferOrderRequest(@NotNull Long warehouseId,
                                          @Valid @AtLeastOneLine List<TransferOrderLineRequest> lines) {
}
