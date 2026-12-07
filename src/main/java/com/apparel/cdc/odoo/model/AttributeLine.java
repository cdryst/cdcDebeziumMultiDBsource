package com.apparel.cdc.odoo.model;

import lombok.Builder;

import java.util.List;

/**
 * Immutable record for AttributeLine data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record AttributeLine(
        Integer attribute_id,
        List<Object> value_ids
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public AttributeLine() {
        this(null, null);
    }
}
