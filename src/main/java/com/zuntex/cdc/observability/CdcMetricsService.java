package com.zuntex.cdc.observability;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * Service for managing CloudWatch metrics with record ID as the main tracking key.
 * This service provides comprehensive metrics collection for CDC events and Odoo operations.
 */

public class CdcMetricsService {
    
    private static final Logger LOGGER = LoggerFactory.getLogger(CdcMetricsService.class);
    
    private final MeterRegistry meterRegistry;

    public CdcMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }
    
    /**
     * Record CDC record processing start (for queue metrics).
     * 
     * @param recordId The database record ID
     * @param table The database table name
     * @param operation The CDC operation
     */
    public void recordCdcRecordStart(String recordId, String table, String operation) {
        incrementQueueSize(recordId);
        LOGGER.debug("Started processing record {} | Table: {} | Operation: {}", recordId, table, operation);
    }
    
    /**
     * Record successful CDC event processing.
     * 
     * @param recordId The database record ID
     * @param table The database table name
     * @param operation The CDC operation
     */
    public void recordCdcEventSuccess(String recordId, String table, String operation) {
        meterRegistry.counter("cdc.events.processed", 
                "service", "cdc-postgres",
                "record_id", recordId,
                "table", table,
                "operation", operation
        ).increment();
        
        LOGGER.debug("Recorded successful CDC event processing for record {} | Table: {} | Operation: {}", recordId, table, operation);
    }
    
    /**
     * Record failed CDC event processing.
     * 
     * @param recordId The database record ID
     * @param table The database table name
     * @param operation The CDC operation
     * @param error The exception that occurred
     */
    public void recordCdcEventFailed(String recordId, String table, String operation, Exception error) {
        meterRegistry.counter("cdc.events.failed", 
                "service", "cdc-postgres",
                "record_id", recordId,
                "table", table,
                "operation", operation,
                "error_type", error.getClass().getSimpleName()
        ).increment();
        
        LOGGER.debug("Recorded failed CDC event processing for record {} | Table: {} | Operation: {} | Error: {}",
                recordId, table, operation, error.getMessage());
    }
    
    /**
     * Record successful Odoo operation (counters only, timing handled by @Timed).
     * 
     * @param operation The Odoo operation performed
     * @param recordId The record ID being processed
     */
    public void recordOdooOperationSuccess(String operation, String recordId) {
        meterRegistry.counter("odoo.operations.success", 
                "service", "cdc-postgres",
                "operation", operation,
                "record_id", recordId
        ).increment();
        
        LOGGER.debug("Recorded successful Odoo operation: {} for record {}", operation, recordId);
    }
    
    /**
     * Record failed Odoo operation (counters only, timing handled by @Timed).
     * 
     * @param operation The Odoo operation that failed
     * @param recordId The record ID being processed
     * @param error The exception that occurred
     */
    public void recordOdooOperationFailed(String operation, String recordId, Exception error) {
        meterRegistry.counter("odoo.operations.failed", 
                "service", "cdc-postgres",
                "operation", operation,
                "record_id", recordId,
                "error_type", Optional.ofNullable(error).map(Exception::getClass).map(Class::getSimpleName).orElse("unknown")
        ).increment();
        
        LOGGER.debug("Recorded failed Odoo operation: {} for record {} | Error: {}",
                operation, recordId, Optional.ofNullable(error).map(Exception::getMessage).orElse(""));
    }
    
    /**
     * Record a CDC event that was skipped (not processed).
     * 
     * @param recordId The record ID that was skipped
     * @param table The table name
     * @param skipReason The reason for skipping
     */
    public void recordCdcEventSkipped(String recordId, String table, String skipReason) {
        meterRegistry.counter("cdc.event.skipped", 
                "service", "cdc-postgres",
                "table", table,
                "skip_reason", skipReason,
                "record_id", recordId
        ).increment();
        
        LOGGER.debug("Recorded skipped CDC event for record {} | Table: {} | Reason: {}",
                recordId, table, skipReason);
    }

    /**
     * Increment CDC queue size counter.
     * 
     * @param recordId The record ID being queued
     */
    public void incrementQueueSize(String recordId) {
        meterRegistry.counter("cdc.queue.size", 
                "service", "cdc-postgres",
                "record_id", recordId
        ).increment();
        
        LOGGER.debug("Incremented queue size for record {}", recordId);
    }

}
