package com.zuntex.cdc.odoo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Bom {
    private Integer id;
    private Integer product_id;
    private Integer product_tmpl_id;
    private Double product_qty;
    private Object bom_line_ids;
    private Integer company_id;
}
