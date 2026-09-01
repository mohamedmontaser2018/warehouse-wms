package com.wms.mapper;

import com.wms.dto.inventory.OnhandDto;
import com.wms.entity.Onhand;
import org.springframework.stereotype.Component;

@Component
public class OnhandMapper {
    public OnhandDto toDto(Onhand onhand) {
        return new OnhandDto(
                onhand.getId(),
                onhand.getItem().getId(),
                onhand.getItem().getSku(),
                onhand.getItem().getBarcode(),
                onhand.getLocator().getId(),
                onhand.getLocator().getCode(),
                onhand.getLocator().getSubinventory().getCode(),
                onhand.getQuantity(),
                onhand.getAllocatedQuantity(),
                onhand.getAvailableQuantity());
    }
}
