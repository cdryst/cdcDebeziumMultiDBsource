package com.apparel.cdc.observability;

import com.amazonaws.xray.entities.Segment;
import com.amazonaws.xray.entities.Subsegment;
import com.apparel.cdc.utils.CdcConstants;
import com.apparel.cdc.utils.LoggingUtils;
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
     * @param segment         The X-Ray segment to add context to
     * @param recordId        The record ID
     * @param businessContext Map of business context attributes
     */
    public void addBusinessContext(final Segment segment, final String recordId, final Map<String, Object> businessContext) {
        if (segment != null) {
            for (final Map.Entry<String, Object> entry : businessContext.entrySet()) {
                segment.putMetadata(CdcConstants.FIELD_BUSINESS, entry.getKey(), entry.getValue());
            }

            segment.putMetadata(CdcConstants.FIELD_BUSINESS, "entity_id", recordId);

            LOGGER.debug("Added business context for record {}: {}", recordId, businessContext);
        }
    }

    public void addBusinessContext(final Subsegment segment, final String recordId, final Map<String, Object> businessContext) {
        if (segment != null) {
            for (final Map.Entry<String, Object> entry : businessContext.entrySet()) {
                segment.putMetadata(CdcConstants.FIELD_BUSINESS, entry.getKey(), entry.getValue());
            }

            segment.putMetadata(CdcConstants.FIELD_BUSINESS, "entity_id", recordId);

            LOGGER.debug("Added business context for record {}: {}", recordId, businessContext);
        }
    }

    /**
     * Add error information to the current trace.
     *
     * @param segment  The X-Ray segment to add error information to
     * @param recordId The record ID where the error occurred
     * @param error    The exception that occurred
     */
    public void addErrorToTrace(final Segment segment, final String recordId, final Exception error) {
        if (segment != null) {
            segment.setError(true);

            segment.putMetadata("error", "record_id", recordId);
            segment.putMetadata("error", "error_type", error.getClass().getSimpleName());
            segment.putMetadata("error", "error_message", error.getMessage());
            segment.putMetadata("error", "error_time", System.currentTimeMillis());

            final StackTraceElement[] stackTrace = error.getStackTrace();
            final StringBuilder stackTraceStr = new StringBuilder();
            for (int i = 0; i < Math.min(10, stackTrace.length); i++) {
                stackTraceStr.append(stackTrace[i].toString()).append((char) 10);
            }
            segment.putMetadata("error", "stack_trace", stackTraceStr.toString());

            LoggingUtils.debug(LOGGER, "Added error to trace for record {}: {}", recordId, error.getMessage());
        }
    }

    /**
     * Mark the current trace as failed with a custom message.
     *
     * @param segment       The X-Ray segment to mark as failed
     * @param recordId      The record ID
     * @param failureReason The reason for the failure
     */
    public void markTraceFailed(final Segment segment, final String recordId, final String failureReason) {
        if (segment != null) {
            segment.setError(true);
            segment.putMetadata("failure", "record_id", recordId);
            segment.putMetadata("failure", "reason", failureReason);
            segment.putMetadata("failure", "timestamp", System.currentTimeMillis());

            LOGGER.debug("Marked trace as failed for record {}: {}", recordId, failureReason);
        }
    }
}