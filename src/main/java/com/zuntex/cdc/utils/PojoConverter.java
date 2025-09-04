package com.zuntex.cdc.utils;

import java.util.HashMap;
import java.util.Map;
import java.lang.reflect.Field;

public class PojoConverter {
    public static Map<String, Object> convertToMap(Object obj) throws IllegalAccessException {
        Map<String, Object> map = new java.util.concurrent.ConcurrentHashMap<>();
        Class<?> clazz = obj.getClass();

        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true); // Allow access to private fields
            Object value = field.get(obj);
            if (value != null) {
                map.put(field.getName(), value);
            }
        }
        return map;
    }
}
