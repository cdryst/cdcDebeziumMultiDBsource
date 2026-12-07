package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

/**
 * Immutable record for Work Order data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record WorkOrder(
        Integer id,
        String name,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer workcenter_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id,
        Double duration,
        String state
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public WorkOrder() {
        this(null, null, null, null, null, null);
    }
}
