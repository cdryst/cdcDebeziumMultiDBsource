package com.zuntex.cdc.observability;

import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.entities.Segment;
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
}