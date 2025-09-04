package com.zuntex.cdc.odoo.model;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AttributeLine {
    @JsonProperty("attribute_id")
    private Integer attribute_id;
    @JsonProperty("value_ids")
    private List<Object> value_ids;
}
