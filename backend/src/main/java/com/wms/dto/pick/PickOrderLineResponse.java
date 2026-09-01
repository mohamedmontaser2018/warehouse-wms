package com.wms.dto.pick;

import java.math.BigDecimal;
import java.util.List;

public record PickOrderLineResponse(Long id, Long itemId, String itemSku, String itemBarcode,
                                     BigDecimal quantityRequested, BigDecimal quantityAllocated,
                                     BigDecimal quantityPicked, String lineStatus,
                                     List<AllocationDto> allocations) {
}
