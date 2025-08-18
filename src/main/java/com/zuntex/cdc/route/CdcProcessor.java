package com.zuntex.cdc.route;

import java.util.Map;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.apache.kafka.connect.data.Struct;
import org.apache.kafka.connect.source.SourceRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CdcProcessor implements Processor {
	
	private static final Logger log = LoggerFactory.getLogger(CdcProcessor.class);

	@Override
	public void process(Exchange exchange) throws Exception {
		
		Map<?, ?> body = exchange.getIn().getBody(Map.class);
		Map<String, Object> sourceMetadata = exchange.getIn().getHeader("CamelDebeziumSourceMetadata", Map.class);

		String table = (String) sourceMetadata.get("table");
		log.info("📌 Tabla modificada: {}", table);
		log.info("🧾 Body: {}", body);
		log.info("SourceMetadata:",sourceMetadata);
		
		// Paso 1: Obtener el SourceRecord completo
        SourceRecord record = exchange.getIn().getBody(SourceRecord.class);
        if (record == null) {
            System.out.println("SourceRecord es null. Saltando evento.");
            return;
        }

        // Paso 2: Obtener el valor (envelope con before, after, op, etc.)
        Struct value = (Struct) record.value();
        if (value == null) {
            System.out.println("Valor (Struct) es null. Probablemente un heartbeat o evento de control.");
            return;
        }

        Struct before = (Struct) value.get("before");
        Struct after = (Struct) value.get("after");
        String op = value.getString("op"); // c, u, d

        System.out.println("======= EVENTO DEBEZIUM =======");
        System.out.println("Operación: " + op);
	
        /*
		switch (table) {
			case "clients_client" -> handleClienteEvent(body);
			case "bom" -> handleBomEvent(body);
			case "materials_materialp" -> handleMaterialpEvent(body);
			case "bom_header_bom" -> handleBomHeaderEvent(body);
			default -> log.warn("Tabla no reconocida: {}", table);
		}
		*/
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
	
	private void handleBomHeaderEvent(Map<?, ?> body) {
		log.info("Procesando BOM Header: {}", body);
		// lógica personalizada
	}

}
