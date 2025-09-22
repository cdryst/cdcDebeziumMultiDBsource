package com.zuntex.cdc.odoo.model;

import com.fasterxml.jackson.annotation.JsonProperty;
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
        @JsonProperty("product_tmpl_id")
        Object product_tmpl_id,  // Can be Integer or List<Object> [id, display_name]
        List<List<Object>> attribute_line_ids
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ProductProduct() {
        this(null, null, null, null, null);
    }
    
    /**
     * Helper method to extract the ID from product_tmpl_id
     * Handles both Integer and List<Object> formats
     */
    public Integer getProductTemplateId() {
        if (product_tmpl_id instanceof Integer) {
            return (Integer) product_tmpl_id;
        } else if (product_tmpl_id instanceof List) {
            @SuppressWarnings("unchecked")
            List<Object> list = (List<Object>) product_tmpl_id;
            if (!list.isEmpty() && list.getFirst() instanceof Integer) {
                return (Integer) list.getFirst();
            }
        }
        return null;
    }

}
