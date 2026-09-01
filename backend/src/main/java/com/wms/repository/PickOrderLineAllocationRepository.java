package com.wms.repository;

import com.wms.entity.PickOrderLineAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PickOrderLineAllocationRepository extends JpaRepository<PickOrderLineAllocation, Long> {
    List<PickOrderLineAllocation> findByPickOrderLineId(Long pickOrderLineId);
}
