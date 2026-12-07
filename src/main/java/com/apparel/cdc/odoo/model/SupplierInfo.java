package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

/**
 * Immutable record for SupplierInfo data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record SupplierInfo(
        Integer id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer partner_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer product_tmpl_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer product_uom_id,  // Unit of measure (required field)
        Double price,
        Double min_qty,
        String date_start,  // Changed from Date to String
        String date_end,    // Changed from Date to String
        Integer delay,      // Lead time in days
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer currency_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public SupplierInfo() {
        this(null, null, null, null, null, null, null, null, null, null, null);
    }
}
