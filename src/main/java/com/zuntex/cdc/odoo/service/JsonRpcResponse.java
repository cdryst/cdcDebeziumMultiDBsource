package com.zuntex.cdc.odoo.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class JsonRpcResponse {
    @JsonProperty("jsonrpc")
    private String jsonrpc;
    
    private Object result;
    private JsonRpcError error;
    private String id;
    
    @Data
    public static class JsonRpcError {
        private int code;
        private String message;
        private Object data;
    }
}
