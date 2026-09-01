package com.wms.repository;

import com.wms.entity.Subinventory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubinventoryRepository extends JpaRepository<Subinventory, Long> {
    List<Subinventory> findByWarehouseId(Long warehouseId);
}
