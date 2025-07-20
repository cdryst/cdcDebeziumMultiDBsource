package com.zuntex.cdc.route;

import org.apache.camel.builder.RouteBuilder;

public class DebeziumRoute extends RouteBuilder {

    private final String offsetStorageFileName;
    private final String host;
    private final String username;
    private final String password;
    private final String db;
    private final String topicPrefix;
    private final String databasePort;
    private final String schemaIncludeList;
    private final String tableIncludeList;
    private final CdcProcessor cdcProcessor;

    public DebeziumRoute(
        final String offsetStorageFileName, final String host, final String username, 
        final String password, final String db, final String topicPrefix, 
        final String databasePort, final String schemaIncludeList, final String tableIncludeList, final CdcProcessor cdcProcessor) {
        
        this.offsetStorageFileName = offsetStorageFileName;
        this.host = host;
        this.username = username;
        this.password = password;
        this.db = db;
        this.topicPrefix = topicPrefix;
        this.databasePort = databasePort;
        this.schemaIncludeList = schemaIncludeList;
        this.tableIncludeList = tableIncludeList;
        this.cdcProcessor = cdcProcessor;
    }

    @Override
    public void configure() throws Exception {
        var routeConfig = String.format("""
                debezium-postgres:dbz-postgres?offsetStorageFileName=%s
                &databaseHostName=%s
                &databaseUser=%s
                &databasePassword=%s
                &databaseDbname=%s
                &pluginName=pgoutput
                &topicPrefix=%s
                &databasePort=%s
                &snapshotMode=never
                &schemaIncludeList=%s
                &tableIncludeList=%s""",
                offsetStorageFileName, host, username, password, db, topicPrefix, databasePort, schemaIncludeList, tableIncludeList);

        from(routeConfig)
                .routeId("cdc-postgres-route")
                .log("EVENTO DEBEZIUM: ${body}")
                .log("Tabla detectada: ${headers.CamelDebeziumSourceMetadata[table]}")
                .process(cdcProcessor);

    }
}
