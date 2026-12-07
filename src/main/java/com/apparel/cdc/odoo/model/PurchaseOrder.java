package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

import java.util.Date;

/**
 * Immutable record for Purchase Order data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record PurchaseOrder(
        Integer id,
        String name,
        @JsonProperty("partner_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer partnerId,
        @JsonProperty("company_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer companyId,
        @JsonProperty("currency_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer currencyId,
        String origin,
        @JsonProperty("date_order")
        Date dateOrder,
        @JsonProperty("date_planned")
        Date datePlanned,
        @JsonProperty("picking_type_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer pickingTypeId,
        @JsonProperty("x_cpo")
        String xCpo,  // Custom field for CPO reference
        String state  // Purchase order state (e.g., "rfq", "purchase")
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public PurchaseOrder() {
        this(null, null, null, null, null, null, null, null, null, null, null);
    }
}
