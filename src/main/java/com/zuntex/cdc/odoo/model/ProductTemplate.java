package com.zuntex.cdc.odoo.model;

import lombok.Builder;

import java.util.List;

/**
 * Immutable record for ProductTemplate data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record ProductTemplate(
        Integer id,
        String name,
        String type,
        Integer uom_id,
        Integer categ_id,
        String default_code,
        Integer company_id,
        Integer product_tmpl_id,
        List<List<Object>> seller_ids,
        List<List<Object>> attribute_line_ids,
        List<Integer> route_ids  // Add this field for stock routes
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ProductTemplate() {
        this(null, null, null, null, null, null, null, null, null, null, null);
    }
}
