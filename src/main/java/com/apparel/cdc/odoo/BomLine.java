package com.apparel.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class BomLine {
    @JsonProperty("master_id")
    private String masterId;
    @JsonProperty("default_code")
    private String defaultCode;
    private String name;
    @JsonProperty("product_qty")
    private BigDecimal productQty;
    @JsonProperty("product_id")
    private Integer productId;
    private String measure;
    private String vendor;
    private Double weight;
    @JsonProperty("operation_id")
    private Integer operationId;
}
