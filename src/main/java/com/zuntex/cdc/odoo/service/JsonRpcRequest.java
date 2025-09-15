package com.zuntex.cdc.odoo.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class JsonRpcRequest {
    @JsonProperty("jsonrpc")
    private final String jsonrpc = "2.0";
    
    private final String method;
    private final Object params;
    private final String id;
    
    public JsonRpcRequest(String method, Object params, String id) {
        this.method = method;
        this.params = params;
        this.id = id;
    }
    
    // Single POJO for both authentication and execute params
    @Data
    @Builder
    public static class Params {
        private final String service;
        private final String method;
        private final List<Object> args;
    }
}
