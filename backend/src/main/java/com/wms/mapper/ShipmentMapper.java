package com.wms.mapper;

import com.wms.dto.shipment.ShipmentLineResponse;
import com.wms.dto.shipment.ShipmentResponse;
import com.wms.entity.Shipment;
import com.wms.entity.ShipmentLine;
import org.springframework.stereotype.Component;

@Component
public class ShipmentMapper {

    public ShipmentResponse toResponse(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getId(),
                shipment.getShipmentNumber(),
                shipment.getPickOrder().getId(),
                shipment.getWarehouse().getId(),
                shipment.getShipmentStatus(),
                shipment.getShippedAt(),
                shipment.getLines().stream().map(this::toLineResponse).toList());
    }

    public ShipmentLineResponse toLineResponse(ShipmentLine line) {
        return new ShipmentLineResponse(
                line.getId(),
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getLocator().getId(),
                line.getLocator().getCode(),
                line.getQuantityShipped());
    }
}
