package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

import java.util.List;

/**
 * Immutable record for ProductProduct data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record ProductProduct(
        Integer id,
        String name,
        String default_code,
        @JsonProperty("productTmplId")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer product_tmpl_id,  // Now handled by deserializer
        List<List<Object>> attribute_line_ids
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ProductProduct() {
        this(null, null, null, null, null);
    }
}
