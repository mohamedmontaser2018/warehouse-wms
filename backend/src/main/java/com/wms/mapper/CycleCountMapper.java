package com.wms.mapper;

import com.wms.dto.cyclecount.CycleCountLineResponse;
import com.wms.dto.cyclecount.CycleCountResponse;
import com.wms.entity.CycleCount;
import com.wms.entity.CycleCountLine;
import org.springframework.stereotype.Component;

@Component
public class CycleCountMapper {

    public CycleCountResponse toResponse(CycleCount cycleCount) {
        return new CycleCountResponse(
                cycleCount.getId(),
                cycleCount.getCycleCountNumber(),
                cycleCount.getWarehouse().getId(),
                cycleCount.getCountStatus(),
                cycleCount.getLines().stream().map(this::toLineResponse).toList());
    }

    public CycleCountLineResponse toLineResponse(CycleCountLine line) {
        return new CycleCountLineResponse(
                line.getId(),
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getLocator().getId(),
                line.getLocator().getCode(),
                line.getSystemQuantity(),
                line.getCountedQuantity(),
                line.getVariance(),
                line.getLineStatus());
    }
}
