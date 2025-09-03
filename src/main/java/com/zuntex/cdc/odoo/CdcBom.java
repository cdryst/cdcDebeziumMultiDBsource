package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CdcBom {
    public Customer customer;
    public Style style;
}
