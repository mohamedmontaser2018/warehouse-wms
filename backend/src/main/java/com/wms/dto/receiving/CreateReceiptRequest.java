package com.wms.dto.receiving;

import com.wms.validation.AtLeastOneLine;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;

import java.util.List;

public record CreateReceiptRequest(@NotNull Long warehouseId,
                                    String referenceNumber,
                                    String supplierName,
                                    @Valid @AtLeastOneLine List<ReceiptLineRequest> lines) {
}
