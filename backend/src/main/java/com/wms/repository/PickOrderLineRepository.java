package com.wms.repository;

import com.wms.entity.PickOrderLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PickOrderLineRepository extends JpaRepository<PickOrderLine, Long> {

    List<PickOrderLine> findByPickOrderId(Long pickOrderId);

    /**
     * Records how much of this line has actually been allocated so far.
     * Called after each successful Onhand#tryAllocate, inside the same
     * transaction, guarded so a line can never show more allocated than
     * requested even if called twice.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE PickOrderLine l
               SET l.quantityAllocated = l.quantityAllocated + :qty,
                   l.version = l.version + 1
             WHERE l.id = :lineId
               AND l.quantityAllocated + :qty <= l.quantityRequested
            """)
    int tryIncrementAllocated(@Param("lineId") Long lineId, @Param("qty") BigDecimal qty);
}
