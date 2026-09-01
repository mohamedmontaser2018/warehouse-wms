package com.wms.dto.receiving;

import java.util.List;

public record ReceiptResponse(Long id, String receiptNumber, Long warehouseId, String referenceNumber,
                               String supplierName, String receiptStatus, List<ReceiptLineResponse> lines) {
}
