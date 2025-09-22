package com.zuntex.cdc.odoo.model;

import lombok.Builder;

import java.util.Date;

/**
 * Immutable record for Purchase Order data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record PurchaseOrder(
        Integer id,
        String name,
        Integer partner_id,
        Integer company_id,
        Integer currency_id,
        Object order_line,
        String origin,
        Date date_order,
        Date date_planned,
        Integer picking_type_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public PurchaseOrder() {
        this(null, null, null, null, null, null, null, null, null, null);
    }
}
