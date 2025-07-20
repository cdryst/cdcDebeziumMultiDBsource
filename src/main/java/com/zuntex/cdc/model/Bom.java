package com.zuntex.cdc.model;

public record Bom(
        Long id,
        String code,
        Long product_id, // Many2one to product.product
        Long product_tmpl_id, // Many2one to product.template
        Double product_qty,
        String type // "normal", "phantom", "kit"
) {

}
