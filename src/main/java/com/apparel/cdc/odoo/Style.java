package com.apparel.cdc.odoo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class Style {
    private String description;
    private String name;
    private Integer externalId;
    private List<ColorVariant> colors;
    private List<PoHeader> cpos;
}
