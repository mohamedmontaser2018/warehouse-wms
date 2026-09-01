package com.wms.dto.pick;

import java.math.BigDecimal;

public record AllocationDto(Long locatorId, String locatorCode, BigDecimal quantity) {
}
