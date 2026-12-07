package com.apparel.cdc.config;

import com.apparel.cdc.mssql.repository.CpoDRepository;
import com.apparel.cdc.mssql.repository.ETallasPRepository;
import com.apparel.cdc.mssql.service.CortesSProcessingService;
import com.apparel.cdc.observability.CdcMetricsService;
import com.apparel.cdc.observability.CdcTracingService;
import com.apparel.cdc.odoo.service.OdooClient;
import com.apparel.cdc.odoo.service.OdooFenixService;
import com.apparel.cdc.route.CdcFenixProcessor;
import com.apparel.cdc.route.CdcSistemasIntegradosProcessor;
import com.apparel.cdc.route.MssqlDebeziumRoute;
import com.apparel.cdc.route.PostgresDebeziumRoute;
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

    // PostgreSQL specific properties
    @Value("${debezium.postgres.host}")
    private String postgresHost;

    @Value("${debezium.postgres.username}")
    private String postgresUsername;

    @Value("${debezium.postgres.password}")
    private String postgresPassword;

    @Value("${debezium.postgres.db}")
    private String postgresDb;

    @Value("${debezium.postgres.topic-prefix}")
    private String postgresTopicPrefix;

    @Value("${debezium.postgres.database-port}")
    private String postgresDatabasePort;

    @Value("${debezium.postgres.schema-include-list}")
    private String postgresSchemaIncludeList;

    @Value("${debezium.postgres.table-include-list}")
    private String postgresTableIncludeList;

    // MSSQL specific properties
    @Value("${debezium.mssql.host}")
    private String mssqlHost;

    @Value("${debezium.mssql.instance}")
    private String mssqlInstance;

    @Value("${debezium.mssql.username}")
    private String mssqlUsername;

    @Value("${debezium.mssql.password}")
    private String mssqlPassword;

    @Value("${debezium.mssql.db}")
    private String mssqlDb;

    @Value("${debezium.mssql.topic-prefix}")
    private String mssqlTopicPrefix;

    @Value("${debezium.mssql.database-port}")
    private String mssqlDatabasePort;

    @Value("${debezium.mssql.table-include-list}")
    private String mssqlTableIncludeList;

    // Offset Storage Database Configuration
    @Value("${offset.storage.db.host}")
    private String offsetStorageHost;

    @Value("${offset.storage.db.port}")
    private int offsetStoragePort;

    @Value("${offset.storage.db.name}")
    private String offsetStorageDatabase;

    @Value("${offset.storage.db.user}")
    private String offsetStorageUser;

    @Value("${offset.storage.db.password}")
    private String offsetStoragePassword;

    @Bean
    public OdooClient odooClient() {
        return new OdooClient(this.odooUrl, this.odooDb, this.odooToken, this.odooUsername);
    }

    @Bean
    public PostgresDebeziumRoute postgresDebeziumRoute(final CdcFenixProcessor cdcFenixProcessor) {
        return new PostgresDebeziumRoute(postgresHost, postgresUsername, postgresPassword, postgresDb, postgresTopicPrefix, postgresDatabasePort, postgresSchemaIncludeList, postgresTableIncludeList, offsetStorageHost, offsetStoragePort, offsetStorageDatabase, offsetStorageUser, offsetStoragePassword, cdcFenixProcessor);
    }

    @Bean
    public MssqlDebeziumRoute mssqlDebeziumRoute(final CdcSistemasIntegradosProcessor cdcSistemasIntegradosProcessor) {
        return new MssqlDebeziumRoute(mssqlHost, mssqlInstance, mssqlUsername, mssqlPassword, mssqlDb, mssqlTopicPrefix, mssqlDatabasePort, mssqlTableIncludeList, offsetStorageHost, offsetStoragePort, offsetStorageDatabase, offsetStorageUser, offsetStoragePassword, cdcSistemasIntegradosProcessor);
    }

    @Bean
    public CdcFenixProcessor cdcFenixProcessor(final OdooFenixService odooFenixService, final CdcTracingService tracingService, final CdcMetricsService metricsService) {
        return new CdcFenixProcessor(odooFenixService, tracingService, metricsService);
    }

    @Bean
    public CdcSistemasIntegradosProcessor cdcSSIIProcessor(final CdcTracingService tracingService,
                                                           final CdcMetricsService metricsService, final CortesSProcessingService cortesSProcessingService) {
        return new CdcSistemasIntegradosProcessor(tracingService, metricsService, cortesSProcessingService);
    }

    @Bean
    public OdooFenixService odooService(final OdooClient odooClient, final CdcTracingService tracingService, final CdcMetricsService metricsService) {
        return new OdooFenixService(odooClient, odooCompanyManufactura, odooCompanyComercial, tracingService, metricsService);
    }

    @Bean
    public CdcMetricsService metricsService(final MeterRegistry meterRegistry) {
        return new CdcMetricsService(meterRegistry);
    }

    @Bean
    public CdcTracingService tracingService() {
        return new CdcTracingService();
    }

    @Bean
    public CortesSProcessingService cortesSProcessingService(
            final CpoDRepository cpoDRepository,
            final ETallasPRepository eTallasPRepository,
            final OdooFenixService odooFenixService) {
        return new CortesSProcessingService(cpoDRepository, eTallasPRepository, odooFenixService);
    }
}