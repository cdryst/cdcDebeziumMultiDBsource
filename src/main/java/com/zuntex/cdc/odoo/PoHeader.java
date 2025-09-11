package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PoHeader {
    @JsonProperty("externalID")
    public Integer externalId;
    
    public List<PoLine> lines;
}
