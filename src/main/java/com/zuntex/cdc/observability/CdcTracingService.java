package com.zuntex.cdc.observability;

import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.entities.Segment;
import com.amazonaws.xray.entities.Subsegment;
import lombok.val;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Service for managing X-Ray distributed tracing with record ID as the main tracing key.
 * This service provides comprehensive tracing capabilities for CDC events.
 */
public class CdcTracingService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CdcTracingService.class);

    /**
     * Start a new X-Ray trace for a CDC record processing.
     * The record ID is used as the main identifier for tracing.
     *
     * @param recordId  The database record ID (primary key)
     * @param table     The database table name
     * @param operation The CDC operation (create, update, delete, read)
     */
    public void startCdcRecordTrace(String recordId, String table, String operation) {
        try (val segment = AWSXRay.beginSegment("CDC-Record-Processing")) {

            segment.putMetadata("cdc", "record_id", recordId);
            segment.putMetadata("cdc", "table", table);
            segment.putMetadata("cdc", "operation", operation);
            segment.putMetadata("cdc", "service", "cdc-postgres");

            segment.putMetadata("business", "entity_id", recordId);
            segment.putMetadata("business", "entity_type", table);
            segment.putMetadata("business", "operation_type", operation);

            segment.putMetadata("timing", "start_time", System.currentTimeMillis());
        }

        LOGGER.debug("Started X-Ray trace for record {} | Table: {} | Operation: {}", recordId, table, operation);
    }

    /**
     * Add Odoo operation context to the current trace.
     *
     * @param operation The Odoo operation being performed
     * @param recordId  The record ID being processed
     */
    public void addOdooOperationContext(String operation, String recordId) {
        try (val subsegment = AWSXRay.beginSubsegment("Odoo-" + operation)) {

            subsegment.putMetadata("odoo", "operation", operation);
            subsegment.putMetadata("odoo", "record_id", recordId);
            subsegment.putMetadata("odoo", "service", "odoo-api");

            subsegment.putMetadata("business", "odoo_operation", operation);
            subsegment.putMetadata("business", "entity_id", recordId);
        }

        LOGGER.debug("Started Odoo operation trace: {} for record {}", operation, recordId);
    }

    /**
     * Add business context to the current trace.
     *
     * @param recordId        The record ID
     * @param businessContext Map of business context attributes
     */
    public void addBusinessContext(String recordId, Map<String, Object> businessContext) {

        Segment currentSegment = AWSXRay.getCurrentSegment();
        if (currentSegment != null) {
            for (Map.Entry<String, Object> entry : businessContext.entrySet()) {
                currentSegment.putMetadata("business", entry.getKey(), entry.getValue());
            }

            currentSegment.putMetadata("business", "entity_id", recordId);

            LOGGER.debug("Added business context for record {}: {}", recordId, businessContext);
        }

    }

    /**
     * Add error information to the current trace.
     *
     * @param recordId The record ID where the error occurred
     * @param error    The exception that occurred
     */
    public void addErrorToTrace(String recordId, Exception error) {

        Segment currentSegment = AWSXRay.getCurrentSegment();
        if (currentSegment != null) {
            currentSegment.setError(true);

            currentSegment.putMetadata("error", "record_id", recordId);
            currentSegment.putMetadata("error", "error_type", error.getClass().getSimpleName());
            currentSegment.putMetadata("error", "error_message", error.getMessage());
            currentSegment.putMetadata("error", "error_time", System.currentTimeMillis());

            StackTraceElement[] stackTrace = error.getStackTrace();
            StringBuilder stackTraceStr = new StringBuilder();
            for (int i = 0; i < Math.min(10, stackTrace.length); i++) {
                stackTraceStr.append(stackTrace[i].toString()).append("\n");
            }
            currentSegment.putMetadata("error", "stack_trace", stackTraceStr.toString());

            LOGGER.debug("Added error to trace for record {}: {}", recordId, error.getMessage());
        }

    }

    /**
     * Mark the current trace as failed with a custom message.
     *
     * @param recordId      The record ID
     * @param failureReason The reason for the failure
     */
    public void markTraceFailed(String recordId, String failureReason) {

        Segment currentSegment = AWSXRay.getCurrentSegment();
        if (currentSegment != null) {
            currentSegment.setError(true);
            currentSegment.putMetadata("failure", "record_id", recordId);
            currentSegment.putMetadata("failure", "reason", failureReason);
            currentSegment.putMetadata("failure", "timestamp", System.currentTimeMillis());

            LOGGER.debug("Marked trace as failed for record {}: {}", recordId, failureReason);
        }

    }

    /**
     * End the current subsegment (for Odoo operations).
     */
    public void endSubsegment() {
        try {
            AWSXRay.endSubsegment();
            LOGGER.debug("Ended X-Ray subsegment");
        } catch (Exception e) {
            LOGGER.error("Failed to end X-Ray subsegment: {}", e.getMessage());
        }
    }

    /**
     * End the current segment (for CDC record processing).
     */
    public void endSegment() {
        try {
            Segment currentSegment = AWSXRay.getCurrentSegment();
            if (currentSegment != null) {
                currentSegment.putMetadata("timing", "end_time", System.currentTimeMillis());

                Object startTime = currentSegment.getMetadata().get("timing");
                if (startTime instanceof Map) {
                    Object startTimeValue = ((Map<?, ?>) startTime).get("start_time");
                    if (startTimeValue instanceof Number) {
                        long duration = System.currentTimeMillis() - ((Number) startTimeValue).longValue();
                        currentSegment.putMetadata("timing", "duration_ms", duration);
                    }
                }
            }

            AWSXRay.endSegment();
            LOGGER.debug("Ended X-Ray segment");

        } catch (Exception e) {
            LOGGER.error("Failed to end X-Ray segment: {}", e.getMessage());
        }
    }
}