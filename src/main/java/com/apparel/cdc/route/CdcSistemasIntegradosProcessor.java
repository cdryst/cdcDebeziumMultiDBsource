package com.apparel.cdc.route;

import com.amazonaws.xray.AWSXRay;
import com.apparel.cdc.mssql.service.CortesSProcessingService;
import com.apparel.cdc.observability.CdcMetricsService;
import com.apparel.cdc.observability.CdcTracingService;
import com.apparel.cdc.utils.CdcConstants;
import io.micrometer.core.annotation.Timed;
import lombok.val;
import org.apache.camel.Exchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

import static com.apparel.cdc.utils.LoggingUtils.error;
import static com.apparel.cdc.utils.LoggingUtils.warn;

public class CdcSistemasIntegradosProcessor extends CdcProcessor {

    private static final Logger LOGGER = LoggerFactory.getLogger(CdcSistemasIntegradosProcessor.class);

    private final CdcTracingService tracingService;
    private final CdcMetricsService metricsService;
    private final CortesSProcessingService cortesSProcessingService;

    public CdcSistemasIntegradosProcessor(final CdcTracingService tracingService,
                                          final CdcMetricsService metricsService, final CortesSProcessingService cortesSProcessingService) {
        this.tracingService = tracingService;
        this.metricsService = metricsService;
        this.cortesSProcessingService = cortesSProcessingService;
    }

    @Override
    @Timed(value = "cdc.record.processing.time",
            description = "Time taken to process CDC records",
            extraTags = {"service", CdcConstants.SERVICE_CDC_MSSQL})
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
                    case "CORTES" -> {
                        LOGGER.info("Processing CORTES");
                        // TODO: Implement CORTES processing logic if needed
                    }
                    case "CORTES_S" -> {
                        LOGGER.info("Processing CORTES_S");
                        processCortesS(body, operation);
                    }
                    default -> LOGGER.warn("Tabla no reconocida: {}", table);
                }

                // Record successful processing
                metricsService.recordCdcEventSuccess(recordId, table, operation);
                LOGGER.info("Successfully processed record {} | Table: {} | Operation: {}", recordId, table, operation);

            } catch (Exception e) {
                // Record failed processing
                metricsService.recordCdcEventFailed(recordId, table, operation, e);
                tracingService.addErrorToTrace(segment, recordId, e);
                tracingService.markTraceFailed(segment, recordId, "Processing failed: " + e.getMessage());
                error(LOGGER, "Failed to process record {} | Table: {} | Operation: {} | Error: {}",
                        recordId, table, operation, e.getMessage(), e);
                throw e;
            } finally {
                // End main transaction segment
                try {
                    finishTracingSegment(segment);
                    AWSXRay.endSegment();
                } catch (Exception e) {
                    warn(LOGGER, "Failed to end X-Ray segment: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * Process CORTES_S table changes.
     * When ESTADO = 'C', trigger MO confirmation process for the specific record.
     */
    private void processCortesS(Map<?, ?> body, String operation) {
        if (!operation.equals("update")) {
            return;
        }

        // Extract ESTADO from the body
        String estado = (String) body.get("ESTADO");
        LOGGER.info("CORTES_S ESTADO: {}", estado);

        // Only process if ESTADO is 'C' (ready for confirmation)
        if ("C".equals(estado)) {
            LOGGER.info("CORTES_S with ESTADO='C' detected, processing specific record");
            // Process the specific CORTES_S record from CDC
            cortesSProcessingService.processSpecificCortesSRecord(body);
            LOGGER.info("MO confirmation process completed successfully for record");

        } else {
            LOGGER.info("CORTES_S ESTADO is not 'C', skipping MO confirmation process");
        }
    }
}
