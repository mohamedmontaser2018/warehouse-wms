package com.wms.mapper;

import com.wms.dto.receiving.ReceiptLineResponse;
import com.wms.dto.receiving.ReceiptResponse;
import com.wms.entity.Receipt;
import com.wms.entity.ReceiptLine;
import org.springframework.stereotype.Component;

@Component
public class ReceiptMapper {

    public ReceiptResponse toResponse(Receipt receipt) {
        return new ReceiptResponse(
                receipt.getId(),
                receipt.getReceiptNumber(),
                receipt.getWarehouse().getId(),
                receipt.getReferenceNumber(),
                receipt.getSupplierName(),
                receipt.getReceiptStatus(),
                receipt.getLines().stream().map(this::toLineResponse).toList());
    }

    public ReceiptLineResponse toLineResponse(ReceiptLine line) {
        return new ReceiptLineResponse(
                line.getId(),
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getItem().getBarcode(),
                line.getQuantityExpected(),
                line.getQuantityReceived(),
                line.getQuantityPutAway(),
                line.getLineStatus());
    }
}
