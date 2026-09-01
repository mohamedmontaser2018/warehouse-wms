package com.wms.dto.shipment;

import java.time.LocalDateTime;
import java.util.List;

public record ShipmentResponse(Long id, String shipmentNumber, Long pickOrderId, Long warehouseId,
                                String shipmentStatus, LocalDateTime shippedAt, List<ShipmentLineResponse> lines) {
}
