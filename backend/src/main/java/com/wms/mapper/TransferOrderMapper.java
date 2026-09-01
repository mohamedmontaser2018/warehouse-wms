package com.wms.mapper;

import com.wms.dto.transfer.TransferOrderLineResponse;
import com.wms.dto.transfer.TransferOrderResponse;
import com.wms.entity.TransferOrder;
import com.wms.entity.TransferOrderLine;
import org.springframework.stereotype.Component;

@Component
public class TransferOrderMapper {

    public TransferOrderResponse toResponse(TransferOrder order) {
        return new TransferOrderResponse(
                order.getId(),
                order.getTransferNumber(),
                order.getWarehouse().getId(),
                order.getTransferStatus(),
                order.getLines().stream().map(this::toLineResponse).toList());
    }

    public TransferOrderLineResponse toLineResponse(TransferOrderLine line) {
        return new TransferOrderLineResponse(
                line.getId(),
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getFromLocator().getId(),
                line.getFromLocator().getCode(),
                line.getToLocator().getId(),
                line.getToLocator().getCode(),
                line.getQuantity(),
                line.getLineStatus());
    }
}
