package com.zuntex.cdc.odoo.model;

import lombok.Builder;

/**
 * Immutable record for Purchase Order data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record PurchaseOrder(
    Integer id,
    Integer partner_id,
    Integer company_id,
    Integer currency_id,
    Object order_line,
    String origin
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public PurchaseOrder() {
        this(null, null, null, null, null, null);
    }
}
