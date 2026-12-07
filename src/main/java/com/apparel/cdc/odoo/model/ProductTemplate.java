package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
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
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer uom_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer categ_id,
        String default_code,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer product_tmpl_id,
        Boolean is_storable,
        Double weight,
        List<List<Object>> seller_ids,
        List<List<Object>> attribute_line_ids,
        List<Integer> route_ids  // Add this field for stock routes
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ProductTemplate() {
        this(null, null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
