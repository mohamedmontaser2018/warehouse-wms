package com.wms.repository;

import com.wms.entity.TransferOrderLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferOrderLineRepository extends JpaRepository<TransferOrderLine, Long> {
    List<TransferOrderLine> findByTransferOrderId(Long transferOrderId);
}
