package com.wms.dto.receiving;

import java.math.BigDecimal;

public record ReceiptLineResponse(Long id, Long itemId, String itemSku, String itemBarcode,
                                   BigDecimal quantityExpected, BigDecimal quantityReceived,
                                   BigDecimal quantityPutAway, String lineStatus) {
}
