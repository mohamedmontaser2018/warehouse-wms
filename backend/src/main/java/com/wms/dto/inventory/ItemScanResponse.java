package com.wms.dto.inventory;

import com.wms.dto.common.ItemDto;

import java.math.BigDecimal;
import java.util.List;

/**
 * What the mobile app's barcode scanner renders: scan ITEM-10021 -> item
 * details + on-hand + locator(s), exactly the payload the scanning feature
 * is built around.
 */
public record ItemScanResponse(ItemDto item, BigDecimal totalOnHand, BigDecimal totalAvailable,
                                List<OnhandDto> onhandByLocator) {
}
