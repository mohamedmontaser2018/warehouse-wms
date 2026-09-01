package com.wms.repository;

import com.wms.entity.Locator;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface LocatorRepository extends JpaRepository<Locator, Long> {

    Optional<Locator> findBySubinventoryIdAndCode(Long subinventoryId, String code);

    List<Locator> findBySubinventoryId(Long subinventoryId);

    /**
     * THE CAPACITY GUARD - part 1 of the put-away centerpiece.
     *
     * Atomically checks-and-increments a locator's aggregate current_quantity
     * in a single guarded UPDATE: the WHERE clause re-evaluates
     * "current_quantity + :qty <= max_capacity" against whatever value is
     * currently committed for this row. Postgres takes a row lock on the
     * first matching UPDATE; a second, concurrent UPDATE against the SAME
     * locator blocks until the first commits, then re-evaluates the WHERE
     * clause against the post-commit value - so two racing scans that would
     * together exceed capacity (even though neither alone would) cannot both
     * succeed: whichever commits first raises current_quantity, and the
     * second's WHERE clause then correctly fails.
     *
     * Returns the number of rows updated: 1 on success, 0 if the guard
     * failed (capacity would be exceeded) - the caller must treat 0 as a
     * hard rejection, never retry-with-smaller-quantity silently.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Locator l
               SET l.currentQuantity = l.currentQuantity + :qty,
                   l.version = l.version + 1
             WHERE l.id = :locatorId
               AND (l.maxCapacity IS NULL OR l.currentQuantity + :qty <= l.maxCapacity)
            """)
    int tryReserveCapacity(@Param("locatorId") Long locatorId, @Param("qty") BigDecimal qty);

    /** Releases previously-reserved capacity (used when a transfer/put-away is reversed). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Locator l
               SET l.currentQuantity = l.currentQuantity - :qty,
                   l.version = l.version + 1
             WHERE l.id = :locatorId
               AND l.currentQuantity - :qty >= 0
            """)
    int releaseCapacity(@Param("locatorId") Long locatorId, @Param("qty") BigDecimal qty);
}
