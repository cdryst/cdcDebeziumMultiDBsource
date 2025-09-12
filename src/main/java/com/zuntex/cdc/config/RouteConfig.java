package com.zuntex.cdc.config;

import com.zuntex.cdc.observability.CdcMetricsService;
import com.zuntex.cdc.observability.CdcTracingService;
import com.zuntex.cdc.odoo.service.OdooClient;
import com.zuntex.cdc.odoo.service.OdooFenixService;
import com.zuntex.cdc.route.CdcFenixProcessor;
import com.zuntex.cdc.route.DebeziumRoute;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteConfig {

    @Value("${odoo.token}")
    private String odooToken;

    @Value("${odoo.db}")
    private String odooDb;

    @Value("${odoo.url}")
    private String odooUrl;

    @Value("${odoo.username}")
    private String odooUsername;

    @Value("${odoo.company.manufactura}")
    private Integer odooCompanyManufactura;

    @Value("${odoo.company.comercial}")
    private Integer odooCompanyComercial;

    @Value("${debezium.offset-storage-file-name}")
    private String offsetStorageFileName;

    @Value("${debezium.host}")
    private String host;

    @Value("${debezium.username}")
    private String username;

    @Value("${debezium.password}")
    private String password;

    @Value("${debezium.db}")
    private String db;

    @Value("${debezium.topic-prefix}")
    private String topicPrefix;

    @Value("${debezium.database-port}")
    private String databasePort;

    @Value("${debezium.schema-include-list}")
    private String schemaIncludeList;

    @Value("${debezium.table-include-list}")
    private String tableIncludeList;


    @Bean
    public OdooClient odooClient() {
        return new OdooClient(this.odooUrl, this.odooDb, this.odooToken, this.odooUsername);
    }

    @Bean
    public DebeziumRoute debeziumRoute(CdcFenixProcessor cdcFenixProcessor) {
        return new DebeziumRoute(offsetStorageFileName, host, username, password, db, topicPrefix, databasePort, schemaIncludeList, tableIncludeList, cdcFenixProcessor);
    }

    @Bean
    public CdcFenixProcessor cdcProcessor(OdooFenixService odooFenixService, CdcTracingService tracingService, CdcMetricsService metricsService) {
        return new CdcFenixProcessor(odooFenixService, tracingService, metricsService);
    }

    @Bean
    public OdooFenixService odooService(OdooClient odooClient, CdcTracingService tracingService, CdcMetricsService metricsService) {
        return new OdooFenixService(odooClient, odooCompanyManufactura, odooCompanyComercial, tracingService, metricsService);
    }

    @Bean
    public CdcMetricsService metricsService(MeterRegistry meterRegistry) {
        return new CdcMetricsService(meterRegistry);
    }

    @Bean
    public CdcTracingService tracingService() {
        return new CdcTracingService();
    }

}