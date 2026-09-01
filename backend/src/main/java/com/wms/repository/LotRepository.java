package com.wms.repository;

import com.wms.entity.Lot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LotRepository extends JpaRepository<Lot, Long> {
    Optional<Lot> findByItemIdAndLotNumber(Long itemId, String lotNumber);
}
