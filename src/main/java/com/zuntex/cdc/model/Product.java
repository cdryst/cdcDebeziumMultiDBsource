package com.zuntex.cdc.model;

public record Product (
        Long id,
        String name,
        String type, // "consu", "service", "product"
        Double lst_price, // Sale price
        Double standard_price, // Cost price
        String description_internal,
        String template_id // Many2one to product.template
) {}