package com.apparel.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ColorVariant {
    public String color;
    public String size;
    public Bom bom;
}
