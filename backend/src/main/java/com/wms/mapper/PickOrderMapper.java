package com.wms.mapper;

import com.wms.dto.pick.AllocationDto;
import com.wms.dto.pick.PickOrderLineResponse;
import com.wms.dto.pick.PickOrderResponse;
import com.wms.entity.PickOrder;
import com.wms.entity.PickOrderLine;
import com.wms.entity.PickOrderLineAllocation;
import com.wms.repository.PickOrderLineAllocationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PickOrderMapper {

    private final PickOrderLineAllocationRepository allocationRepository;

    public PickOrderResponse toResponse(PickOrder pickOrder) {
        return new PickOrderResponse(
                pickOrder.getId(),
                pickOrder.getPickOrderNumber(),
                pickOrder.getWarehouse().getId(),
                pickOrder.getOrderType(),
                pickOrder.getPickStatus(),
                pickOrder.getLines().stream().map(this::toLineResponse).toList());
    }

    public PickOrderLineResponse toLineResponse(PickOrderLine line) {
        var allocations = allocationRepository.findByPickOrderLineId(line.getId()).stream()
                .map(this::toAllocationDto)
                .toList();
        return new PickOrderLineResponse(
                line.getId(),
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getItem().getBarcode(),
                line.getQuantityRequested(),
                line.getQuantityAllocated(),
                line.getQuantityPicked(),
                line.getLineStatus(),
                allocations);
    }

    private AllocationDto toAllocationDto(PickOrderLineAllocation allocation) {
        return new AllocationDto(allocation.getLocator().getId(), allocation.getLocator().getCode(), allocation.getQuantity());
    }
}
