package com.wms.dto.inventory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryTransactionDto(Long id, Long itemId, String itemSku, String transactionType,
                                       BigDecimal quantity, BigDecimal oldQuantity, BigDecimal newQuantity,
                                       String sourceType, Long sourceId, String notes, LocalDateTime createdAt) {
}
