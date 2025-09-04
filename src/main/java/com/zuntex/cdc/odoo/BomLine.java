package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class BomLine {

    @JsonProperty("master_id")
    public String master_id;

    public String default_code;
    public String name;

    public BigDecimal product_qty;
    public Integer product_id;
    public String measure;

    public String vendor;
}
