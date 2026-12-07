package com.apparel.cdc.odoo.model;

import lombok.Builder;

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
