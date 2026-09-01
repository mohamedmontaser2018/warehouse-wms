package com.wms.reporting;

import java.math.BigDecimal;

public record OnhandSummaryDto(Long itemId, String itemSku, String itemBarcode,
                                BigDecimal totalQuantity, BigDecimal totalAllocated, BigDecimal totalAvailable) {
}
