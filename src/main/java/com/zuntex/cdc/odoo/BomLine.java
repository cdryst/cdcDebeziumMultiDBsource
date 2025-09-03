package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public class BomLine {

    @JsonProperty("master_id")
    public String masterId;

    public String code;
    public String description;

    public BigDecimal qty;
    public String measure;

    public String proveedor;
}
