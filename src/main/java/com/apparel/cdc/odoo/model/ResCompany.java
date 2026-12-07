package com.apparel.cdc.odoo.model;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

public record ResCompany(
        Integer id,
        String name,
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer partner_id,  // Many2one field returns [ID, Name] array
        @JsonDeserialize(using = OdooIdDeserializer.class)
        Integer company_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ResCompany() {
        this(null, null, null, null);
    }
}
