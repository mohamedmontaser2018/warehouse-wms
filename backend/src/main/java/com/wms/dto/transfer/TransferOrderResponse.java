package com.wms.dto.transfer;

import java.util.List;

public record TransferOrderResponse(Long id, String transferNumber, Long warehouseId, String transferStatus,
                                     List<TransferOrderLineResponse> lines) {
}
