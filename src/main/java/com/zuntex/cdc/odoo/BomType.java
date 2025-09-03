package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class BomType {

    public String name; // THREAD
    public List<BomLine> lines;

}
