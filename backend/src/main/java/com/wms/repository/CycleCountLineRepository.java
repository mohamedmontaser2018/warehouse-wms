package com.wms.repository;

import com.wms.entity.CycleCountLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CycleCountLineRepository extends JpaRepository<CycleCountLine, Long> {
    List<CycleCountLine> findByCycleCountId(Long cycleCountId);
}
