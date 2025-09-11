package com.zuntex.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for UnitOfMeasure data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record UnitOfMeasure(
    Integer id,
    String name,
    String company_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public UnitOfMeasure() {
        this(null, null, null);
    }
}
