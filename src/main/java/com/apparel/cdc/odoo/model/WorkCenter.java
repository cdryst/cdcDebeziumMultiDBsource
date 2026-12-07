package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

/**
 * Immutable record for Work Center data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record WorkCenter(
        Integer id,
        String name,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public WorkCenter() {
        this(null, null, null);
    }
}
