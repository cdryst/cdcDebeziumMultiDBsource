package com.zuntex.cdc.route;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.amazonaws.xray.AWSXRay;
import com.zuntex.cdc.observability.CdcMetricsService;
import com.zuntex.cdc.observability.CdcTracingService;
import com.zuntex.cdc.odoo.CdcBom;
import com.zuntex.cdc.odoo.OdooService;
import io.micrometer.core.annotation.Timed;
import lombok.val;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Optional;


public class CdcProcessor implements Processor {

    private static final Logger LOGGER = LoggerFactory.getLogger(CdcProcessor.class);

    private final OdooService odooService;
    private final CdcTracingService tracingService;
    private final CdcMetricsService metricsService;
    private final ObjectMapper objectMapper;

    public CdcProcessor(OdooService odooService, CdcTracingService tracingService, CdcMetricsService metricsService) {
        this.odooService = odooService;
        this.tracingService = tracingService;
        this.metricsService = metricsService;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    @Timed(value = "cdc.record.processing.time",
            description = "Time taken to process CDC records",
            extraTags = {"service", "cdc-postgres"})
    public void process(Exchange exchange) throws Exception {
        Map<?, ?> body = exchange.getIn().getBody(Map.class);
        Map<String, Object> sourceMetadata = exchange.getIn().getHeader("CamelDebeziumSourceMetadata", Map.class);

        // Extract record ID from CamelDebeziumKey header (primary key)
        String recordId = getRecordId(exchange);
        String table = (String) sourceMetadata.get("table");
        String operation = getOperationFromEvent(exchange.getIn().getHeaders());

        // Start main transaction segment
        val segment = AWSXRay.beginSegment("CDC-Record-Processing");
        segment.putMetadata("cdc", "record_id", recordId);
        segment.putMetadata("cdc", "table", table);
        segment.putMetadata("cdc", "operation", operation);
        segment.putMetadata("cdc", "service", "cdc-postgres");
        segment.putMetadata("business", "entity_id", recordId);
        segment.putMetadata("business", "entity_type", table);
        segment.putMetadata("business", "operation_type", operation);
        segment.putMetadata("timing", "start_time", System.currentTimeMillis());

        // Start metrics
        metricsService.recordCdcRecordStart(recordId, table, operation);

        LOGGER.info("Processing record {} | Table: {} | Operation: {}", recordId, table, operation);
        LOGGER.info("Body: {}", body);
        LOGGER.info("SourceMetadata: {}", sourceMetadata);

        try {
            switch (table) {
                case "clients_client" -> handleClienteEvent(body, recordId);
                case "bom" -> handleBomEvent(body, recordId);
                case "materials_materialp" -> handleMaterialpEvent(body, recordId);
                case "bom_header_bom" -> handleBomHeaderEvent(body, recordId);
                case "materials_masterthreadcode" -> handleMaterialMasterThread(body, recordId);
                case "bom_header_style" -> handleBomHeaderStyle(body, recordId);
                default -> LOGGER.warn("Tabla no reconocida: {}", table);
            }

            // Record successful processing
            metricsService.recordCdcEventSuccess(recordId, table, operation);
            LOGGER.info("Successfully processed record {} | Table: {} | Operation: {}", recordId, table, operation);

        } catch (Exception e) {
            // Record failed processing
            metricsService.recordCdcEventFailed(recordId, table, operation, e);
            tracingService.addErrorToTrace(recordId, e);
            tracingService.markTraceFailed(recordId, "Processing failed: " + e.getMessage());
            LOGGER.error("Failed to process record {} | Table: {} | Operation: {} | Error: {}",
                    recordId, table, operation, e.getMessage(), e);
            throw e;
        } finally {
            // End main transaction segment
            try {
                segment.putMetadata("timing", "end_time", System.currentTimeMillis());
                Object startTime = segment.getMetadata().get("timing");
                if (startTime instanceof Map) {
                    Object startTimeValue = ((Map<?, ?>) startTime).get("start_time");
                    if (startTimeValue instanceof Number) {
                        long duration = System.currentTimeMillis() - ((Number) startTimeValue).longValue();
                        segment.putMetadata("timing", "duration_ms", duration);
                    }
                }
                AWSXRay.endSegment();
            } catch (Exception e) {
                LOGGER.warn("Failed to end X-Ray segment: {}", e.getMessage());
            }
        }
    }

    @Timed(value = "cdc.table.processing.time",
            description = "Time taken to process bom_header_style events",
            extraTags = {"table", "bom_header_style", "service", "cdc-postgres"})
    private void handleBomHeaderStyle(Map<?, ?> body, String recordId) {
        LOGGER.info("Procesando bom_header_style for record {}: {}", recordId, body);

        Object styleName = getFieldValue(body, "name");
        if (styleName != null) {
            tracingService.addBusinessContext(recordId, Map.of(
                    "style_name", styleName,
                    "entity_type", "bom_header_style"
            ));
            LOGGER.info("Processing style '{}' for record {}", styleName, recordId);
        }

        // Add specific business logic here
    }

    @Timed(value = "cdc.odoo.operation.time",
            description = "Time taken for Odoo operations",
            extraTags = {"table", "materials_masterthreadcode", "service", "cdc-postgres"})
    private void handleMaterialMasterThread(Map<?, ?> body, String recordId) {
        LOGGER.info("Procesando materials_masterthreadcode for record {}: {}", recordId, body);

        try {
            Map<String, String> result = parseToMap(body.toString());
            String code = result.get("code");

            // Add business context
            tracingService.addBusinessContext(recordId, Map.of(
                    "thread_code", code,
                    "entity_type", "materials_masterthreadcode"
            ));

            try (val subsegment = AWSXRay.beginSubsegment("Odoo-search_category_thread")) {
                subsegment.putMetadata("odoo", "operation", "search_category_thread");
                subsegment.putMetadata("odoo", "record_id", recordId);
                subsegment.putMetadata("business", "thread_code", code);

                Integer idCategoryMaster = odooService.searchCategoryThread(code);

                if (idCategoryMaster == null) {
                    // Create new category
                    try (val createSubsegment = AWSXRay.beginSubsegment("Odoo-create_category_thread")) {
                        createSubsegment.putMetadata("odoo", "operation", "create_category_thread");
                        createSubsegment.putMetadata("odoo", "record_id", recordId);
                        createSubsegment.putMetadata("business", "thread_code", code);

                        odooService.newCategoryThread(code);
                        metricsService.recordOdooOperationSuccess("create_category_thread", recordId);

                        LOGGER.info("Created new category thread for record {}: {}", recordId, code);
                    }
                } else {
                    metricsService.recordOdooOperationSuccess("search_category_thread", recordId);
                    LOGGER.info("Category thread already exists for record {}: {}", recordId, code);
                }
            }

        } catch (Exception e) {
            metricsService.recordOdooOperationFailed("category_thread_operation", recordId, e);
            tracingService.addErrorToTrace(recordId, e);
            LOGGER.error("Failed to process master thread category for record {}: {}", recordId, e.getMessage());
            throw new RuntimeException("Failed to process master thread category for record " + recordId, e);
        }
    }

    @Timed(value = "cdc.table.processing.time",
            description = "Time taken to process client events",
            extraTags = {"table", "clients_client", "service", "cdc-postgres"})
    private void handleClienteEvent(Map<?, ?> body, String recordId) {
        LOGGER.info("Procesando CLIENTE for record {}: {}", recordId, body);

        // Add business context
        Object clientName = getFieldValue(body, "name");
        if (clientName != null) {
            tracingService.addBusinessContext(recordId, Map.of(
                    "client_name", clientName,
                    "entity_type", "clients_client"
            ));
            LOGGER.info("Processing client '{}' for record {}", clientName, recordId);
        }

        // Add specific client processing logic here
    }

    @Timed(value = "cdc.table.processing.time",
            description = "Time taken to process BOM events",
            extraTags = {"table", "bom", "service", "cdc-postgres"})
    private void handleBomEvent(Map<?, ?> body, String recordId) {
        LOGGER.info("Procesando BOM for record {}: {}", recordId, body);

        // Add business context
        Object bomName = getFieldValue(body, "name");
        if (bomName != null) {
            tracingService.addBusinessContext(recordId, Map.of(
                    "bom_name", bomName,
                    "entity_type", "bom"
            ));
            LOGGER.info("Processing BOM '{}' for record {}", bomName, recordId);
        }

        // Add specific BOM processing logic here
    }

    @Timed(value = "cdc.table.processing.time",
            description = "Time taken to process material events",
            extraTags = {"table", "materials_materialp", "service", "cdc-postgres"})
    private void handleMaterialpEvent(Map<?, ?> body, String recordId) {
        LOGGER.info("Procesando MATERIALP for record {}: {}", recordId, body);

        // Add business context
        Object materialCode = getFieldValue(body, "code");
        if (materialCode != null) {
            tracingService.addBusinessContext(recordId, Map.of(
                    "material_code", materialCode,
                    "entity_type", "materials_materialp"
            ));
            LOGGER.info("Processing material '{}' for record {}", materialCode, recordId);
        }

        // Add specific material processing logic here
    }

    @Timed(value = "cdc.odoo.operation.time",
            description = "Time taken for Odoo BOM header operations",
            extraTags = {"table", "bom_header_bom", "service", "cdc-postgres"})
    private void handleBomHeaderEvent(Map<?, ?> body, String recordId) throws Exception {
        LOGGER.info("Procesando BOM Header for record {}: {}", recordId, body);

        // Add business context
        Object bomHeaderName = getFieldValue(body, "name");
        if (bomHeaderName != null) {
            tracingService.addBusinessContext(recordId, Map.of(
                    "bom_header_name", bomHeaderName,
                    "entity_type", "bom_header_bom"
            ));
            LOGGER.info("Processing BOM header '{}' for record {}", bomHeaderName, recordId);
        }

        // Check approval status before processing
        if (!isRecordApprovedForProcessing(body, recordId, "bom_header_bom")) {
            return; // Stop processing if not approved
        }

        try (val subsegment = AWSXRay.beginSubsegment("Odoo-process_bom_header")) {
            subsegment.putMetadata("odoo", "operation", "process_bom_header");
            subsegment.putMetadata("odoo", "record_id", recordId);
            subsegment.putMetadata("odoo", "service", "odoo-api");
            subsegment.putMetadata("business", "odoo_operation", "process_bom_header");
            subsegment.putMetadata("business", "entity_id", recordId);

            val jsonData = body.get("json_data").toString();
            val cdcRoot = objectMapper.readValue(jsonData, CdcBom.class);

            odooService.bomHeader(cdcRoot);
            metricsService.recordOdooOperationSuccess("process_bom_header", recordId);

            LOGGER.info("Successfully processed BOM header for record {}", recordId);
        } catch (Exception e) {
            metricsService.recordOdooOperationFailed("process_bom_header", recordId, e);
            tracingService.addErrorToTrace(recordId, e);
            throw e;
        }
    }

    public static Map<String, String> parseToMap(String input) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        // Transformar {a=b, c=d} → {"a":"b","c":"d"}
        String json = input
                .replaceAll("=", "\":\"")
                .replaceAll(", ", "\",\"")
                .replaceAll("\\{", "{\"")
                .replaceAll("}", "\"}");

        return mapper.readValue(json, Map.class);
    }

    /**
     * Extract record ID from CDC event data using CamelDebeziumKey
     * This is the main identifier for tracing
     */
    private String getRecordId(Exchange exchange) {
        // First try to get the primary key from CamelDebeziumKey header
        Object debeziumKey = exchange.getIn().getHeader("CamelDebeziumKey");
        if (debeziumKey != null) {
            return debeziumKey.toString();
        }

        // Fallback to extracting from body data
        Map<?, ?> body = exchange.getIn().getBody(Map.class);
        if (body == null) return "unknown";

        // Try to get ID from various locations in the body
        Object id = getFieldValue(body, "id");
        if (id != null) {
            return id.toString();
        }

        // If no ID found, generate one based on content hash
        return "record_" + Math.abs(body.hashCode());
    }

    /**
     * Extract operation type from CDC event
     */
    private String getOperationFromEvent(Map<?, ?> eventData) {
        if (eventData == null) return "unknown";

        Object op = eventData.get("CamelDebeziumOperation");
        if (op != null) {
            return switch (op.toString()) {
                case "c" -> "create";
                case "u" -> "update";
                case "d" -> "delete";
                case "r" -> "read";
                default -> op.toString();
            };
        }

        // Check for before/after data to infer operation
        Object before = eventData.get("before");
        Object after = eventData.get("after");

        if (before == null && after != null) {
            return "create";
        } else if (before != null && after == null) {
            return "delete";
        } else if (before != null && after != null) {
            return "update";
        }

        return "unknown";
    }

    /**
     * Extract field value from event data (handles both before/after structures)
     */
    private Object getFieldValue(Map<?, ?> eventData, String fieldName) {
        if (eventData == null) return null;

        // Check direct field access first
        Object directValue = eventData.get(fieldName);
        if (directValue != null) return directValue;

        // Check in 'after' data (for create/update operations)
        Object after = eventData.get("after");
        if (after instanceof Map) {
            Object afterValue = ((Map<?, ?>) after).get(fieldName);
            if (afterValue != null) return afterValue;
        }

        // Check in 'before' data (for update/delete operations)
        Object before = eventData.get("before");
        if (before instanceof Map) {
            Object beforeValue = ((Map<?, ?>) before).get(fieldName);
            if (beforeValue != null) return beforeValue;
        }

        return null;
    }

    /**
     * Check if a record is approved for processing.
     * Only processes records with approvalStatus = 'A'.
     * 
     * @param body The event body data
     * @param recordId The record ID for logging
     * @param table The table name for metrics
     * @return true if approved for processing, false if should be skipped
     */
    private boolean isRecordApprovedForProcessing(Map<?, ?> body, String recordId, String table) {
        Object approvalStatus = getFieldValue(body, "approvalstatus");
        
        if (!Optional.ofNullable(approvalStatus).map(Object::toString).filter("A"::equals).isPresent()) {
            LOGGER.info("Skipping {} processing for record {} - approval status is '{}' (expected 'A')", 
                       table, recordId, approvalStatus);
            tracingService.addBusinessContext(recordId, Map.of(
                    "approval_status", approvalStatus != null ? approvalStatus.toString() : "null",
                    "processing_skipped", true,
                    "skip_reason", "approval_status_not_approved",
                    "table", table
            ));
            // Record metrics for skipped processing
            metricsService.recordCdcEventSkipped(recordId, table, "approval_status_not_approved");
            return false;
        }

        LOGGER.info("{} approved for processing - record {} has approval status '{}'", table, recordId, approvalStatus);
        tracingService.addBusinessContext(recordId, Map.of(
                "approval_status", approvalStatus.toString(),
                "processing_approved", true,
                "table", table
        ));
        return true;
    }
}
