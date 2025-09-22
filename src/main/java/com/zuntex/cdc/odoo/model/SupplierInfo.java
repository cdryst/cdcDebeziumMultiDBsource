package com.zuntex.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for SupplierInfo data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record SupplierInfo(
        Integer id,
        Integer partner_id,
        Integer company_id,
        Integer product_tmpl_id,
        Double price,
        Double min_qty,
        String date_start,  // Changed from Date to String
        String date_end,    // Changed from Date to String
        Integer delay,      // Lead time in days
        Integer currency_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public SupplierInfo() {
        this(null, null, null, null, null, null, null, null, null, null);
    }
}
