package com.wms.repository;

import com.wms.entity.Onhand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OnhandRepository extends JpaRepository<Onhand, Long> {

    Optional<Onhand> findByItemIdAndLocatorId(Long itemId, Long locatorId);

    List<Onhand> findByItemIdAndQuantityGreaterThan(Long itemId, BigDecimal quantity);

    /** Candidate locators for pick allocation, richest available quantity first. */
    @Query("""
            SELECT o FROM Onhand o
             WHERE o.item.id = :itemId AND o.quantity - o.allocatedQuantity > 0
             ORDER BY (o.quantity - o.allocatedQuantity) DESC, o.locator.id ASC
            """)
    List<Onhand> findAllocationCandidates(@Param("itemId") Long itemId);

    @Query("SELECT COALESCE(SUM(o.quantity - o.allocatedQuantity), 0) FROM Onhand o WHERE o.item.id = :itemId")
    BigDecimal totalAvailableForItem(@Param("itemId") Long itemId);

    /**
     * THE CAPACITY/UPSERT HALF OF PUT-AWAY - atomic upsert:
     * INSERT ... ON CONFLICT (item_id, locator_id) DO UPDATE SET quantity =
     * onhand.quantity + EXCLUDED.quantity. Postgres resolves the conflict and
     * applies the increment as a single indivisible statement, so two
     * concurrent put-away scans against the same item/locator are both
     * durably reflected - there is no separate application-side
     * read-then-write step for a second transaction to race against.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO onhand (item_id, locator_id, quantity, allocated_quantity, status, created_at, updated_at, version)
            VALUES (:itemId, :locatorId, :qty, 0, 'ACTIVE', now(), now(), 0)
            ON CONFLICT (item_id, locator_id)
            DO UPDATE SET quantity = onhand.quantity + EXCLUDED.quantity,
                          updated_at = now(),
                          version = onhand.version + 1
            """, nativeQuery = true)
    void upsertIncrement(@Param("itemId") Long itemId, @Param("locatorId") Long locatorId, @Param("qty") BigDecimal qty);

    /**
     * THE PICK-ALLOCATION GUARD - centerpiece #2.
     *
     * Atomically checks-and-increments allocated_quantity on ONE onhand row
     * (one item+locator combo): the WHERE clause re-evaluates
     * "quantity - allocated_quantity >= :qty" against whatever is currently
     * committed. Two concurrent pick-order allocations racing against the
     * same on-hand row cannot both reserve more than is available: Postgres
     * row-locks the first UPDATE to touch this row; the second blocks until
     * the first commits, then re-checks the WHERE clause against the
     * post-commit allocated_quantity - so total allocated_quantity can never
     * exceed quantity, even under a race where both requests together would
     * have exceeded on-hand but neither alone would.
     *
     * Returns rows updated: 1 on success, 0 if there wasn't enough available
     * quantity left on THIS row at the moment the guard was evaluated (the
     * caller falls through to the next candidate locator, if any).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Onhand o
               SET o.allocatedQuantity = o.allocatedQuantity + :qty,
                   o.version = o.version + 1
             WHERE o.id = :onhandId
               AND o.quantity - o.allocatedQuantity >= :qty
            """)
    int tryAllocate(@Param("onhandId") Long onhandId, @Param("qty") BigDecimal qty);

    /**
     * Guarded decrement of physical quantity by whatever is unallocated -
     * used by locator-to-locator transfers, which may only move stock that
     * isn't already reserved for a pick order.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Onhand o
               SET o.quantity = o.quantity - :qty,
                   o.version = o.version + 1
             WHERE o.id = :onhandId
               AND o.quantity - o.allocatedQuantity >= :qty
            """)
    int tryDecrementAvailable(@Param("onhandId") Long onhandId, @Param("qty") BigDecimal qty);

    /** Releases a previously-made allocation (e.g. pick order cancelled before shipping). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Onhand o
               SET o.allocatedQuantity = o.allocatedQuantity - :qty,
                   o.version = o.version + 1
             WHERE o.id = :onhandId
               AND o.allocatedQuantity - :qty >= 0
            """)
    int releaseAllocation(@Param("onhandId") Long onhandId, @Param("qty") BigDecimal qty);

    /**
     * Ships allocated stock: decrements both quantity and allocated_quantity
     * together, guarded so neither can go negative. Used when a pick order
     * line is confirmed picked and shipped.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Onhand o
               SET o.quantity = o.quantity - :qty,
                   o.allocatedQuantity = o.allocatedQuantity - :qty,
                   o.version = o.version + 1
             WHERE o.id = :onhandId
               AND o.quantity - :qty >= 0
               AND o.allocatedQuantity - :qty >= 0
            """)
    int tryShip(@Param("onhandId") Long onhandId, @Param("qty") BigDecimal qty);

    /**
     * Corrects the on-hand quantity to an absolute value during cycle-count
     * posting. Guarded on the expected "before" quantity so a concurrent
     * mutation between reading the variance and posting it is detected
     * (0 rows updated) rather than silently overwritten.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE Onhand o
               SET o.quantity = :newQuantity,
                   o.version = o.version + 1
             WHERE o.id = :onhandId
               AND o.quantity = :expectedOldQuantity
            """)
    int trySetQuantity(@Param("onhandId") Long onhandId,
                        @Param("expectedOldQuantity") BigDecimal expectedOldQuantity,
                        @Param("newQuantity") BigDecimal newQuantity);
}
