package com.zuntex.cdc.utils;

import java.lang.reflect.Field;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

public class PojoConverter {
    private static final SimpleDateFormat ODOO_DATETIME_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private static final SimpleDateFormat ODOO_DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");

    public static Map<String, Object> convertToMap(Object obj) throws IllegalAccessException {
        Map<String, Object> map = new java.util.concurrent.ConcurrentHashMap<>();
        Class<?> clazz = obj.getClass();

        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true); // Allow access to private fields
            Object value = field.get(obj);
            if (value != null) {
                // Convert Date objects to proper string format for Odoo
                if (value instanceof Date date) {
                    String fieldName = field.getName();
                    if (isDateTimeField(fieldName)) {
                        map.put(fieldName, ODOO_DATETIME_FORMAT.format(date));
                    } else if (isDateField(fieldName)) {
                        map.put(fieldName, ODOO_DATE_FORMAT.format(date));
                    } else {
                        // Default to datetime format for unknown date fields
                        map.put(fieldName, ODOO_DATETIME_FORMAT.format(date));
                    }
                } else {
                    map.put(field.getName(), value);
                }
            }
        }
        return map;
    }

    /**
     * Determines if a field name represents a datetime field in Odoo
     */
    private static boolean isDateTimeField(String fieldName) {
        return fieldName.contains("datetime") || 
               fieldName.contains("_date") && !fieldName.endsWith("_date") ||
               fieldName.equals("date_order") ||
               fieldName.equals("commitment_date") ||
               fieldName.equals("create_date") ||
               fieldName.equals("write_date");
    }

    /**
     * Determines if a field name represents a date-only field in Odoo
     */
    private static boolean isDateField(String fieldName) {
        return fieldName.endsWith("_date") && !isDateTimeField(fieldName) ||
               fieldName.equals("date_start") ||
               fieldName.equals("date_end");
    }
}
