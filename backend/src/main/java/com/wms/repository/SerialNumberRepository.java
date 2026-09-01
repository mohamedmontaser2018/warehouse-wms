package com.wms.repository;

import com.wms.entity.SerialNumber;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SerialNumberRepository extends JpaRepository<SerialNumber, Long> {
    Optional<SerialNumber> findBySerialNumber(String serialNumber);
}
