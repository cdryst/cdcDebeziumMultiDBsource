package com.apparel.cdc.route;

import com.amazonaws.xray.entities.Segment;
import com.apparel.cdc.utils.CdcConstants;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.util.Map;

public abstract class CdcProcessor implements Processor {

    protected void finishTracingSegment(final Segment segment) {
        segment.putMetadata("timing", "end_time", System.currentTimeMillis());
        final Map<?, ?> startTime = segment.getMetadata().get("timing");
        if (startTime != null) {
            final Object startTimeValue = startTime.get("start_time");
            if (startTimeValue instanceof Number) {
                final long duration = System.currentTimeMillis() - ((Number) startTimeValue).longValue();
                segment.putMetadata("timing", "duration_ms", duration);
            }
        }
    }

    protected void setBusinessContextSegment(final String recordId, final String table, final String operation, final Segment segment) {
        segment.putMetadata("cdc", "record_id", recordId);
        segment.putMetadata("cdc", "table", table);
        segment.putMetadata("cdc", "operation", operation);
        segment.putMetadata("cdc", "service", "cdc-postgres");
        segment.putMetadata("business", "entity_id", recordId);
        segment.putMetadata("business", "entity_type", table);
        segment.putMetadata("business", "operation_type", operation);
        segment.putMetadata("timing", "start_time", System.currentTimeMillis());
    }


    /**
     * Extract record ID from CDC event data using CamelDebeziumKey
     * This is the main identifier for tracing
     */
    protected String getRecordId(Exchange exchange) {
        String result;

        // First try to get the primary key from CamelDebeziumKey header
        Object debeziumKey = exchange.getIn().getHeader("CamelDebeziumKey");
        if (debeziumKey != null) {
            result = debeziumKey.toString();
        } else {
            // Fallback to extracting from body data
            Map<?, ?> body = exchange.getIn().getBody(Map.class);
            if (body == null) {
                result = CdcConstants.VALUE_UNKNOWN;
            } else {
                // Try to get ID from various locations in the body
                Object recordId = getFieldValue(body, "id");
                if (recordId != null) {
                    result = recordId.toString();
                } else {
                    // If no ID found, generate one based on content hash
                    result = CdcConstants.VALUE_RECORD_PREFIX + Math.abs(body.hashCode());
                }
            }
        }

        return result;
    }

    /**
     * Extract operation type from CDC event
     */
    protected String getOperationFromEvent(Map<?, ?> eventData) {
        String result;

        if (eventData == null) {
            result = CdcConstants.VALUE_UNKNOWN;
        } else {
            Object operation = eventData.get("CamelDebeziumOperation");
            if (operation != null) {
                result = switch (operation.toString()) {
                    case "c" -> "create";
                    case "u" -> "update";
                    case "d" -> "delete";
                    case "r" -> "read";
                    default -> operation.toString();
                };
            } else {
                // Check for before/after data to infer operation
                Object before = eventData.get("before");
                Object after = eventData.get("after");

                if (before == null && after != null) {
                    result = "create";
                } else if (before != null && after == null) {
                    result = "delete";
                } else if (before != null) {
                    result = "update";
                } else {
                    result = CdcConstants.VALUE_UNKNOWN;
                }
            }
        }

        return result;
    }

    /**
     * Extract field value from event data (handles both before/after structures)
     */
    protected Object getFieldValue(final Map<?, ?> eventData, final String fieldName) {
        Object result = null;

        if (eventData != null) {
            // Check direct field access first
            Object directValue = eventData.get(fieldName);
            if (directValue != null) {
                result = directValue;
            } else {
                // Check in 'after' data (for create/update operations)
                Object after = eventData.get("after");
                if (after instanceof Map) {
                    Object afterValue = ((Map<?, ?>) after).get(fieldName);
                    if (afterValue != null) {
                        result = afterValue;
                    }
                }

                // Check in 'before' data (for update/delete operations) if not found yet
                if (result == null) {
                    Object before = eventData.get("before");
                    if (before instanceof Map) {
                        result = ((Map<?, ?>) before).get(fieldName);
                    }
                }
            }
        }

        return result;
    }
}