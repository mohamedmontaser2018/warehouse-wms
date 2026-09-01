package com.wms.dto.transfer;

import java.math.BigDecimal;

public record TransferOrderLineResponse(Long id, Long itemId, String itemSku, Long fromLocatorId,
                                         String fromLocatorCode, Long toLocatorId, String toLocatorCode,
                                         BigDecimal quantity, String lineStatus) {
}
