package com.zuntex.cdc.odoo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductTemplateAttributeValues {
    private Integer id;
    private String product_attribute_value_id;
    private String product_tmpl_id;
}
