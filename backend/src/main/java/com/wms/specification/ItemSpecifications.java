package com.wms.specification;

import com.wms.entity.Item;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/**
 * Composable filters for the item search endpoint - keeps ad-hoc filtering
 * logic out of ItemController/ItemService and out of hand-rolled JPQL.
 */
public final class ItemSpecifications {

    private ItemSpecifications() {
    }

    public static Specification<Item> keywordMatches(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return null;
        }
        String pattern = "%" + keyword.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("sku")), pattern),
                cb.like(cb.lower(root.get("barcode")), pattern),
                cb.like(cb.lower(root.get("name")), pattern));
    }

    public static Specification<Item> categoryEquals(String category) {
        if (!StringUtils.hasText(category)) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    public static Specification<Item> active() {
        return (root, query, cb) -> cb.equal(root.get("status"), "ACTIVE");
    }
}
