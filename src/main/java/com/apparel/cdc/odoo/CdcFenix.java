package com.apparel.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

/**
 * Immutable record for CdcFenix data.
 * Maintains exact field names for Odoo compatibility.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public record CdcFenix(
        Customer customer,
        Style style
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public CdcFenix() {
        this(null, null);
    }
}
