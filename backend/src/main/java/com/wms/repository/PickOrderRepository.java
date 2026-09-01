package com.wms.repository;

import com.wms.entity.PickOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PickOrderRepository extends JpaRepository<PickOrder, Long> {
}
