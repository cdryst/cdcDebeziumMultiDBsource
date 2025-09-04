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
//    "product_id": %s,
//                          "product_tmpl_id": %s,
//                          "product_qty": 1.0,
//                          "bom_line_ids": %s,
//                          "company_id": %s
    private Integer id;
    private Integer product_id;
    private Integer product_tmpl_id;
    private Double product_qty;
    private Object bom_line_ids;
    private Integer company_id;
}
