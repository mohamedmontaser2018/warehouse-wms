package com.wms.repository;

import com.wms.entity.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findByItemIdOrderByCreatedAtDesc(Long itemId);

    List<InventoryTransaction> findBySourceTypeAndSourceId(String sourceType, Long sourceId);
}
