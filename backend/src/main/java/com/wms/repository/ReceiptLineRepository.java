package com.wms.repository;

import com.wms.entity.ReceiptLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ReceiptLineRepository extends JpaRepository<ReceiptLine, Long> {

    List<ReceiptLine> findByReceiptId(Long receiptId);

    /**
     * Guarded put-away increment: a put-away scan can never put away more of
     * a receipt line than was actually received. Same guarded-UPDATE family
     * as LocatorRepository#tryReserveCapacity - 0 rows updated means the
     * guard failed and the caller must reject with OverPutAwayException.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE ReceiptLine r
               SET r.quantityPutAway = r.quantityPutAway + :qty,
                   r.version = r.version + 1
             WHERE r.id = :receiptLineId
               AND r.quantityPutAway + :qty <= r.quantityReceived
            """)
    int tryIncrementPutAway(@Param("receiptLineId") Long receiptLineId, @Param("qty") BigDecimal qty);
}
