package com.zuntex.cdc.route;

import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.odoo.OdooService;


public class CdcProcessor implements Processor {
    private final OdooService odooService;

    public CdcProcessor(OdooService odooService) {
        this.odooService = odooService;
    }

    private static final Logger log = LoggerFactory.getLogger(CdcProcessor.class);

    @Override
    public void process(Exchange exchange) throws Exception {

        Map<?, ?> body = exchange.getIn().getBody(Map.class);
        Map<String, Object> sourceMetadata = exchange.getIn().getHeader("CamelDebeziumSourceMetadata", Map.class);

        String table = (String) sourceMetadata.get("table");
        log.info("📌 Tabla modificada: {}", table);
        log.info("🧾 Body: {}", body);
        log.info("SourceMetadata: {}", sourceMetadata);

        switch (table) {
            case "clients_client" -> handleClienteEvent(body);
            case "bom" -> handleBomEvent(body);
            case "materials_materialp" -> handleMaterialpEvent(body);
            case "bom_header_bom" -> handleBomHeaderEvent(body);
            case "materials_masterthreadcode" -> handleMaterialMasterThread(body);
            case "bom_header_style" -> handleBomHeaderStyle(body);
            default -> log.warn("Tabla no reconocida: {}", table);
        }

    }

    private void handleBomHeaderStyle(Map<?, ?> body) {

        log.info("Procesando bom_header_style: {}", body);

    }

    private void handleMaterialMasterThread(Map<?, ?> body) {
        log.info("Procesando materials_masterthreadcode: {}", body);

        try {
            Map<String, String> result = parseToMap(body.toString());

            Integer idCategoryMaster = odooService.searchCategoryThread(result.get("code"));

            if (idCategoryMaster == null) {
                odooService.newCategoryThread(result.get("code"));
            }


        } catch (Exception ignored) {
        }


    }

    private void handleClienteEvent(Map<?, ?> body) {
        log.info("Procesando CLIENTE: {}", body);
        // lógica personalizada
    }

    private void handleBomEvent(Map<?, ?> body) {
        log.info("Procesando BOM: {}", body);
        // lógica personalizada
    }

    private void handleMaterialpEvent(Map<?, ?> body) {
        log.info("Procesando MATERIALP: {}", body);
        // lógica personalizada
    }

    private void handleBomHeaderEvent(Map<?, ?> body) throws Exception {
        log.info("Procesando BOM Header: {}", body);
        // lógica personalizada

        odooService.bomHeader(body.toString());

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

}
