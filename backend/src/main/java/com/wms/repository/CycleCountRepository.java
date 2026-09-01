package com.wms.repository;

import com.wms.entity.CycleCount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CycleCountRepository extends JpaRepository<CycleCount, Long> {
}
