package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

/**
 * Immutable record for Bom data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record Bom(
        Integer id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer product_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer product_tmpl_id,
        Double product_qty,
        Object bom_line_ids,
        Object operation_ids,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public Bom() {
        this(null, null, null, null, null, null, null);
    }
}
