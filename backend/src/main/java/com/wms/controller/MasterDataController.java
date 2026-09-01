package com.wms.controller;

import com.wms.dto.common.LocatorDto;
import com.wms.dto.common.SubinventoryDto;
import com.wms.dto.common.WarehouseDto;
import com.wms.dto.common.ZoneDto;
import com.wms.service.MasterDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/master-data")
@RequiredArgsConstructor
public class MasterDataController {

    private final MasterDataService masterDataService;

    @GetMapping("/warehouses")
    public List<WarehouseDto> warehouses() {
        return masterDataService.listWarehouses();
    }

    @GetMapping("/warehouses/{warehouseId}/zones")
    public List<ZoneDto> zones(@PathVariable Long warehouseId) {
        return masterDataService.listZones(warehouseId);
    }

    @GetMapping("/warehouses/{warehouseId}/subinventories")
    public List<SubinventoryDto> subinventories(@PathVariable Long warehouseId) {
        return masterDataService.listSubinventories(warehouseId);
    }

    @GetMapping("/subinventories/{subinventoryId}/locators")
    public List<LocatorDto> locators(@PathVariable Long subinventoryId) {
        return masterDataService.listLocators(subinventoryId);
    }
}
