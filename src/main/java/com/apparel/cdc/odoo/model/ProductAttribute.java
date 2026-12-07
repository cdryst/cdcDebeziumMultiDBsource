package com.apparel.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for ProductAttribute data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record ProductAttribute(
        Integer id,
        String name
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ProductAttribute() {
        this(null, null);
    }
}
