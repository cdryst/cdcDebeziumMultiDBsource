package com.apparel.cdc.route;

import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.entities.Segment;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.apparel.cdc.observability.CdcMetricsService;
import com.apparel.cdc.observability.CdcTracingService;
import com.apparel.cdc.odoo.CdcFenix;
import com.apparel.cdc.odoo.service.JsonRpcException;
import com.apparel.cdc.odoo.service.OdooFenixService;
import com.apparel.cdc.utils.CdcConstants;
import com.apparel.cdc.utils.LoggingUtils;
import io.micrometer.core.annotation.Timed;
import lombok.val;
import org.apache.camel.Exchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Optional;


public class CdcFenixProcessor extends CdcProcessor {

    private static final Logger LOGGER = LoggerFactory.getLogger(CdcFenixProcessor.class);

    private final OdooFenixService odooFenixService;
    private final CdcTracingService tracingService;
    private final CdcMetricsService metricsService;
    private final ObjectMapper objectMapper;

    public CdcFenixProcessor(final OdooFenixService odooFenixService, final CdcTracingService tracingService, final CdcMetricsService metricsService) {
        this.odooFenixService = odooFenixService;
        this.tracingService = tracingService;
        this.metricsService = metricsService;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    @Timed(value = "cdc.record.processing.time",
            description = "Time taken to process CDC records",
            extraTags = {"service", CdcConstants.SERVICE_CDC_POSTGRES})
    public void process(Exchange exchange) throws Exception {
        val body = exchange.getIn().getBody(Map.class);
        val sourceMetadata = exchange.getIn().getHeader("CamelDebeziumSourceMetadata", Map.class);

        // Extract record ID from CamelDebeziumKey header (primary key)
        val recordId = getRecordId(exchange);
        val table = (String) sourceMetadata.get("table");
        val operation = getOperationFromEvent(exchange.getIn().getHeaders());

        try (val segment = AWSXRay.beginSegment("CDC-Record-Processing")) {
            setBusinessContextSegment(recordId, table, operation, segment);

            // Start metrics
            metricsService.recordCdcRecordStart(recordId, table, operation);

            LOGGER.info("Processing record {} | Table: {} | Operation: {}", recordId, table, operation);
            LOGGER.info("Body: {}", body);
            LOGGER.info("SourceMetadata: {}", sourceMetadata);

            try {
                switch (table) {
                    case "bom_header_bom" -> handleBomHeaderEvent(body, recordId, segment);
                    case "po_po" -> handlePoEvent(body, recordId, segment);
                    default -> LOGGER.warn("Tabla no reconocida: {}", table);
                }

                // Record successful processing
                metricsService.recordCdcEventSuccess(recordId, table, operation);
                LOGGER.info("Successfully processed record {} | Table: {} | Operation: {}", recordId, table, operation);

            } catch (JsonRpcException e) {
                // Record failed processing
                metricsService.recordCdcEventFailed(recordId, table, operation, e);
                tracingService.addErrorToTrace(segment, recordId, e);
                tracingService.markTraceFailed(segment, recordId, "Processing failed: " + e.getMessage());
                LoggingUtils.error(LOGGER, "Failed to process record {} | Table: {} | Operation: {} | Error: {}",
                        recordId, table, operation, e.getMessage(), e);
                throw e;
            } finally {
                // End main transaction segment
                try {
                    finishTracingSegment(segment);
                    AWSXRay.endSegment();
                } catch (Exception e) {
                    LoggingUtils.warn(LOGGER, "Failed to end X-Ray segment: {}", e.getMessage());
                }
            }
        }
    }

    @Timed(value = "cdc.odoo.operation.time",
            description = "Time taken for Odoo BOM header operations",
            extraTags = {"table", CdcConstants.TABLE_BOM_HEADER_BOM, "service", CdcConstants.SERVICE_CDC_POSTGRES})
    private void handleBomHeaderEvent(Map<?, ?> body, String recordId, Segment segment) throws Exception {
        LOGGER.info("Procesando BOM Header for record {}: {}", recordId, body);

        // Add business context
        Object bomHeaderName = getFieldValue(body, "name");
        if (bomHeaderName != null) {
            tracingService.addBusinessContext(segment, recordId, Map.of(
                    "bom_header_name", bomHeaderName,
                    "entity_type", "bom_header_bom"
            ));
            LOGGER.info("Processing BOM header '{}' for record {}", bomHeaderName, recordId);
        }

        // Check approval status before processing
        if (!isRecordApprovedForProcessing(body, recordId, "bom_header_bom", "approvalstatus", segment)) {
            return; // Stop processing if not approved
        }

        try (val subsegment = AWSXRay.beginSubsegment("Odoo-process_bom_header")) {
            subsegment.putMetadata("odoo", "operation", "process_bom_header");
            subsegment.putMetadata("odoo", "record_id", recordId);
            subsegment.putMetadata("odoo", "service", CdcConstants.SERVICE_ODOO);
            subsegment.putMetadata(CdcConstants.FIELD_BUSINESS, "odoo_operation", CdcConstants.OPERATION_PROCESS_BOM_HEADER);
            subsegment.putMetadata(CdcConstants.FIELD_BUSINESS, "entity_id", recordId);

            val jsonData = body.get("json_data").toString();
            val cdcRoot = objectMapper.readValue(jsonData, CdcFenix.class);

            odooFenixService.processBomHeader(cdcRoot, segment);
            metricsService.recordOdooOperationSuccess("process_bom_header", recordId);

            LOGGER.info("Successfully processed BOM header for record {}", recordId);
        } catch (Exception e) {
            metricsService.recordOdooOperationFailed("process_bom_header", recordId, e);
            tracingService.addErrorToTrace(segment, recordId, e);
            throw e;
        }
    }

    @Timed(value = "cdc.odoo.operation.time",
            description = "Time taken for Odoo PO operations",
            extraTags = {"table", CdcConstants.TABLE_PO_PO, "service", CdcConstants.SERVICE_CDC_POSTGRES})
    private void handlePoEvent(Map<?, ?> body, String recordId, Segment segment) throws Exception {
        LOGGER.info("Procesando PO for record {}: {}", recordId, body);
        // Add business context
        Object poNumber = getFieldValue(body, "po_number");
        if (poNumber != null) {
            tracingService.addBusinessContext(segment, recordId, Map.of(
                    "po_number", poNumber,
                    "entity_type", "po_po"
            ));
            LOGGER.info("Processing PO '{}' for record {}", poNumber, recordId);
        }
        // Check approval status before processing
        if (!isRecordApprovedForProcessing(body, recordId, "po_po", "status", segment)) {
            return; // Stop processing if not approved
        }
        try (val subsegment = AWSXRay.beginSubsegment("Odoo-process_po")) {
            subsegment.putMetadata("odoo", "operation", "process_po");
            subsegment.putMetadata("odoo", "record_id", recordId);
            subsegment.putMetadata("odoo", "service", CdcConstants.SERVICE_ODOO);
            subsegment.putMetadata(CdcConstants.FIELD_BUSINESS, "odoo_operation", CdcConstants.OPERATION_PROCESS_PO);
            subsegment.putMetadata(CdcConstants.FIELD_BUSINESS, "entity_id", recordId);

            val jsonData = body.get("json_data").toString();
            val cdcRoot = objectMapper.readValue(jsonData, CdcFenix.class);

            // Use the new sales order method instead of purchase order
            odooFenixService.processSalesOrders(cdcRoot, subsegment);
            metricsService.recordOdooOperationSuccess("process_po", recordId);

            LOGGER.info("Successfully processed PO for record {}", recordId);
        } catch (Exception e) {
            metricsService.recordOdooOperationFailed("process_po", recordId, e);
            tracingService.addErrorToTrace(segment, recordId, e);
            throw e;
        }
    }

    /**
     * Check if a record is approved for processing.
     * Only processes records with approvalStatus = 'A'.
     *
     * @param body     The event body data
     * @param recordId The record ID for logging
     * @param table    The table name for metrics
     * @param segment  The X-Ray segment for tracing
     * @return true if approved for processing, false if should be skipped
     */
    private boolean isRecordApprovedForProcessing(Map<?, ?> body, String recordId, String table, String fieldName, Segment segment) {
        Object approvalStatus = getFieldValue(body, fieldName);

        if (Optional.ofNullable(approvalStatus).map(Object::toString).filter("A"::equals).isEmpty()) {
            LOGGER.info("Skipping {} processing for record {} - approval status is '{}' (expected 'A')",
                    table, recordId, approvalStatus);
            tracingService.addBusinessContext(segment, recordId, Map.of(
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
        tracingService.addBusinessContext(segment, recordId, Map.of(
                "approval_status", approvalStatus.toString(),
                "processing_approved", true,
                "table", table
        ));
        return true;
    }
}
