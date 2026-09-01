package com.wms.dto.cyclecount;

import java.math.BigDecimal;

public record CycleCountLineResponse(Long id, Long itemId, String itemSku, Long locatorId, String locatorCode,
                                      BigDecimal systemQuantity, BigDecimal countedQuantity,
                                      BigDecimal variance, String lineStatus) {
}
