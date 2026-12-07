package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

/**
 * Immutable record for Routing Operation data (mrp.routing.workcenter).
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record RoutingOperation(
        Integer id,
        String name,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer workcenter_id,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id,
        Double time_cycle,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer bom_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public RoutingOperation() {
        this(null, null, null, null, null, null);
    }
}
