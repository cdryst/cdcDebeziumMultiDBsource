package com.zuntex.cdc.odoo.model;

import java.util.List;

public record ResCompany (
        Integer id,
        String name,
        List<Object> partner_id,  // Many2one field returns [ID, Name] array
        Integer company_id
) {
    /**
     * Default constructor for Jackson deserialization
     */
    public ResCompany() {
        this(null, null, null, null);
    }
    
    public Integer getPartnerId() {
        if (partner_id != null && !partner_id.isEmpty()) {
            return (Integer) partner_id.get(0);  // First element is the ID
        }
        return null;
    }
}
