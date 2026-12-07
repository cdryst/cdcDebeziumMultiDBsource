package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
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
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer partner_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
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
