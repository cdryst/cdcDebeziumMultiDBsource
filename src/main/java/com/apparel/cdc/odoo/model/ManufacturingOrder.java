package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Builder;

import java.util.Date;

/**
 * Immutable record for Manufacturing Order data.
 * Maintains exact field names for Odoo compatibility.
 */
@Builder
public record ManufacturingOrder(
        Integer id,
        String name,
        @JsonProperty("product_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer productId,
        @JsonProperty("product_tmpl_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer productTmplId,
        @JsonProperty("product_qty")
        Double productQty,
        @JsonProperty("company_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer companyId,
        String state,
        @JsonProperty("x_cpo")
        String xCpo,  // Custom field for CPO reference
        @JsonProperty("x_corte")
        String xCorte,  // Custom field for CORTE reference
        @JsonProperty("date_planned_start")
        Date datePlannedStart,
        @JsonProperty("date_planned_finished")
        Date datePlannedFinished,
        @JsonProperty("bom_id")
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer bomId  // BOM ID reference
) {
    public ManufacturingOrder() {
        this(null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
