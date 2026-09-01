package com.wms.dto.inventory;

import java.math.BigDecimal;

public record OnhandDto(Long id, Long itemId, String itemSku, String itemBarcode,
                         Long locatorId, String locatorCode, String subinventoryCode,
                         BigDecimal quantity, BigDecimal allocatedQuantity, BigDecimal availableQuantity) {
}
