package com.zuntex.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for ResPartner data.
 * Maintains exact field names for Odoo compatibility.
 */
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
