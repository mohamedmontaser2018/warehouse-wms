package com.wms.dto.shipment;

import java.math.BigDecimal;

public record ShipmentLineResponse(Long id, Long itemId, String itemSku, Long locatorId,
                                    String locatorCode, BigDecimal quantityShipped) {
}
