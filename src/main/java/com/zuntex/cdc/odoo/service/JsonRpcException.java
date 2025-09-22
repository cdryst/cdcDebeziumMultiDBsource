package com.zuntex.cdc.odoo.service;

public class JsonRpcException extends Exception {
    private final int code;
    private final String message;
    private final Object data;
    
    public JsonRpcException(int code, String message, Object data) {
        super(message);
        this.code = code;
        this.message = message;
        this.data = data;
    }
    
    public JsonRpcException(String message, Throwable cause) {
        super(message, cause);
        this.code = -1;
        this.message = message;
        this.data = null;
    }
    
    public int getCode() {
        return code;
    }
    
    public String getMessage() {
        return message;
    }
    
    public Object getData() {
        return data;
    }
}
