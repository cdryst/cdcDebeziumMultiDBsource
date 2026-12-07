package com.apparel.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for ProductAttributeValue data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record ProductAttributeValue(
        Integer id,
        String name,
        Integer attribute_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ProductAttributeValue() {
        this(null, null, null);
    }
}
