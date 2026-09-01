package com.wms.dto.common;

import java.math.BigDecimal;

public record LocatorDto(Long id, Long subinventoryId, Long zoneId, String code,
                          BigDecimal maxCapacity, BigDecimal currentQuantity) {
}
