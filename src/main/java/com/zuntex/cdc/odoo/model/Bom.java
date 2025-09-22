package com.zuntex.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for Bom data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record Bom(
        Integer id,
        Integer product_id,
        Integer product_tmpl_id,
        Double product_qty,
        Object bom_line_ids,
        Integer company_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public Bom() {
        this(null, null, null, null, null, null);
    }
}
