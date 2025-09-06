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
public class ProductTemplate {
//  {
//                          "name": "%s",
//                          "type": "consu",
//                          "categ_id": 5,
//                          "uom_id": 1,
//                          "company_id": %s,
//                          "attribute_line_ids": [
//                            [
//                              0,
//                              0,
//                              {
//                                "attribute_id": %s,
//                                "value_ids": [[6, 0, %s]]
//                              }
//                            ],
//                            [
//                              0,
//                              0,
//                              {
//                                "attribute_id": %s,
//                                "value_ids": [[6, 0, %s]]
//                              }
//                            ]
//                          ]
//                        }
    private Integer id;
    private String name;
    private String type;
    private Integer uom_id;
    private Integer categ_id;
    private String default_code;
    private Integer company_id;
    private Integer product_tmpl_id;
    private List<List<Object>> seller_ids;
    private List<List<Object>> attribute_line_ids;
}
