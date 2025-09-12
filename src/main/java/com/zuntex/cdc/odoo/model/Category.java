package com.zuntex.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for Category data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record Category(
        Integer id,
        String name,
        Integer parent_id // HILOS
        // company_id field removed as it doesn't exist in this Odoo instance
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public Category() {
        this(null, null, null);
    }
}
