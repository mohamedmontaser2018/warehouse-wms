package com.wms.mapper;

import com.wms.dto.common.ItemDto;
import com.wms.entity.Item;
import org.springframework.stereotype.Component;

@Component
public class ItemMapper {
    public ItemDto toDto(Item item) {
        return new ItemDto(item.getId(), item.getSku(), item.getBarcode(), item.getName(), item.getDescription(),
                item.getUom(), item.getCategory(), item.isLotControlled(), item.isSerialControlled());
    }
}
