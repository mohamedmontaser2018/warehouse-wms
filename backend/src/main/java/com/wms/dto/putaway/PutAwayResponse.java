package com.wms.dto.putaway;

import java.math.BigDecimal;

public record PutAwayResponse(Long itemId, String itemSku, Long locatorId, String locatorCode,
                               BigDecimal quantityPutAway, BigDecimal onhandQuantity,
                               BigDecimal locatorCurrentQuantity, BigDecimal locatorMaxCapacity) {
}
