package com.wms.dto.common;

public record ItemDto(Long id, String sku, String barcode, String name, String description,
                       String uom, String category, boolean lotControlled, boolean serialControlled) {
}
