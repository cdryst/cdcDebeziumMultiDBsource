package com.apparel.cdc.utils;

/**
 * Constants used throughout the CDC application to avoid duplicate literals.
 */
public final class CdcConstants {

    private CdcConstants() {
        // Utility class - prevent instantiation
    }

    // Service names
    public static final String SERVICE_CDC_POSTGRES = "cdc-postgres";
    public static final String SERVICE_CDC_MSSQL = "cdc-mssql";
    public static final String SERVICE_BUSINESS = "business";
    public static final String SERVICE_ODOO = "odoo";

    // Table names
    public static final String TABLE_BOM_HEADER_BOM = "bom_header_bom";
    public static final String TABLE_PO_PO = "po_po";

    // Operation names
    public static final String OPERATION_PROCESS_BOM_HEADER = "process_bom_header";
    public static final String OPERATION_PROCESS_PO = "process_po";

    // Field names
    public static final String FIELD_BUSINESS = "business";

    // Common values
    public static final String VALUE_UNKNOWN = "unknown";
    public static final String VALUE_RECORD_PREFIX = "record_";
}
