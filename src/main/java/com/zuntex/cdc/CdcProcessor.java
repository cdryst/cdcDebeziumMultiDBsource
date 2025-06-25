package com.zuntex.cdc;

import java.util.Map;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class CdcProcessor implements Processor {
	
	private static final Logger log = LoggerFactory.getLogger(CdcProcessor.class);

	@Override
	public void process(Exchange exchange) throws Exception {
		
		Map<?, ?> body = exchange.getIn().getBody(Map.class);
		Map<String, Object> sourceMetadata = exchange.getIn().getHeader("CamelDebeziumSourceMetadata", Map.class);

		String table = (String) sourceMetadata.get("table");
		log.info("📌 Tabla modificada: {}", table);
		log.info("🧾 Body: {}", body);

		switch (table) {
			case "clients_client":
				handleClienteEvent(body);
				break;

			case "bom":
				handleBomEvent(body);
				break;

			case "materials_materialp":
				handleMaterialpEvent(body);
				break;

			default:
				log.warn("Tabla no reconocida: {}", table);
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

}
