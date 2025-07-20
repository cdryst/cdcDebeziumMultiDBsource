package com.zuntex.cdc.model;

public record BomLine(
        Long id,
        Long bom_id, // Many2one to mrp.bom
        Long product_id, // Many2one to product.product
        Double product_qty,
        String product_uom_id
) {
}
