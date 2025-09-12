package com.zuntex.cdc.odoo.model;

import lombok.Builder;

import java.util.Date;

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
        Date date_start,
        Date date_end,
        Integer currency_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public SupplierInfo() {
        this(null, null, null, null, null, null, null, null, null);
    }
}
