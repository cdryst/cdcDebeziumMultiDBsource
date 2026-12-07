package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

/**
 * Immutable record for Category data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record Category(
        Integer id,
        String name,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer parent_id // HILOS
        // companyId field removed as it doesn't exist in this Odoo instance
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public Category() {
        this(null, null, null);
    }
}
