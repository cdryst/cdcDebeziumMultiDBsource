package com.zuntex.cdc.odoo.model;

import lombok.Builder;

import java.util.Date;

/**
 * Immutable record for Sales Order data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record SalesOrder(
        Integer id,
        String name,
        Integer partner_id,
        Integer company_id,
        Integer currency_id,
        Object order_line,
        String origin,
        Date date_order,
        Date commitment_date,
        String state  // Add state field to control order status
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public SalesOrder() {
        this(null, null, null, null, null, null, null, null, null, null);
    }
}
