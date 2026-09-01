package com.wms.dto.pick;

import java.util.List;

public record PickOrderResponse(Long id, String pickOrderNumber, Long warehouseId, String orderType,
                                 String pickStatus, List<PickOrderLineResponse> lines) {
}
