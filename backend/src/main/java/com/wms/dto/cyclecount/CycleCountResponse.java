package com.wms.dto.cyclecount;

import java.util.List;

public record CycleCountResponse(Long id, String cycleCountNumber, Long warehouseId, String countStatus,
                                  List<CycleCountLineResponse> lines) {
}
