package com.zuntex.cdc.odoo.model;

import lombok.Builder;

import java.util.List;

/**
 * Immutable record for ProductProduct data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record ProductProduct(
        Integer id,
        String name,
        String default_code,
        Integer product_tmpl_id,
        List<List<Object>> attribute_line_ids
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ProductProduct() {
        this(null, null, null, null, null);
    }
}
