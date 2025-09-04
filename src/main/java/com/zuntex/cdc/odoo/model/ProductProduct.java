package com.zuntex.cdc.odoo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductProduct {
    private Integer id;
    private String name;
    private String default_code;
    private Integer product_tmpl_id;
    private List<List<Object>> attribute_line_ids;
}
