package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Style {
    /**
     * Nombre "comercial" (último name del JSON)
     */
    public String description;

    /**
     * Código técnico recuperado del PRIMER name antes de externalID
     */
    public String name;

    @JsonProperty("externalID")
    public Integer externalId;

    public List<ColorVariant> colors;

    public List<PoHeader> cpos;

}
