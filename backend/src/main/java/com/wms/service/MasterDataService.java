package com.wms.service;

import com.wms.dto.common.LocatorDto;
import com.wms.dto.common.SubinventoryDto;
import com.wms.dto.common.WarehouseDto;
import com.wms.dto.common.ZoneDto;
import com.wms.entity.Locator;
import com.wms.entity.Subinventory;
import com.wms.entity.Warehouse;
import com.wms.entity.Zone;
import com.wms.repository.LocatorRepository;
import com.wms.repository.SubinventoryRepository;
import com.wms.repository.WarehouseRepository;
import com.wms.repository.ZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MasterDataService {

    private final WarehouseRepository warehouseRepository;
    private final ZoneRepository zoneRepository;
    private final SubinventoryRepository subinventoryRepository;
    private final LocatorRepository locatorRepository;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('MASTERDATA_VIEW')")
    public List<WarehouseDto> listWarehouses() {
        return warehouseRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('MASTERDATA_VIEW')")
    public List<ZoneDto> listZones(Long warehouseId) {
        return zoneRepository.findByWarehouseId(warehouseId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('MASTERDATA_VIEW')")
    public List<SubinventoryDto> listSubinventories(Long warehouseId) {
        return subinventoryRepository.findByWarehouseId(warehouseId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('MASTERDATA_VIEW')")
    public List<LocatorDto> listLocators(Long subinventoryId) {
        return locatorRepository.findBySubinventoryId(subinventoryId).stream().map(this::toDto).toList();
    }

    private WarehouseDto toDto(Warehouse w) {
        return new WarehouseDto(w.getId(), w.getCode(), w.getName());
    }

    private ZoneDto toDto(Zone z) {
        return new ZoneDto(z.getId(), z.getWarehouse().getId(), z.getCode(), z.getName(), z.getZoneType());
    }

    private SubinventoryDto toDto(Subinventory s) {
        return new SubinventoryDto(s.getId(), s.getWarehouse().getId(), s.getCode(), s.getName(), s.getSubinventoryType());
    }

    private LocatorDto toDto(Locator l) {
        return new LocatorDto(l.getId(), l.getSubinventory().getId(),
                l.getZone() != null ? l.getZone().getId() : null, l.getCode(), l.getMaxCapacity(), l.getCurrentQuantity());
    }
}
