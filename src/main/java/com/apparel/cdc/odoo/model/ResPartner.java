package com.apparel.cdc.odoo.model;

import lombok.Builder;

@Builder
public record ResPartner(
        Integer id,
        String name,
        Integer supplier_rank,
        Integer company_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ResPartner() {
        this(null, null, null, null);
    }
}
