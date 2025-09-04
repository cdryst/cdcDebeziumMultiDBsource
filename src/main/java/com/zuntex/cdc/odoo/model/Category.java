package com.zuntex.cdc.odoo.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category {
    private Integer id;
    private String name;
    private Integer parent_id; // HILOS
    // company_id field removed as it doesn't exist in this Odoo instance
}
