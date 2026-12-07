package com.apparel.cdc.route;

import lombok.val;
import org.apache.camel.builder.RouteBuilder;

public class PostgresDebeziumRoute extends RouteBuilder {

    private final String host;
    private final String username;
    private final String password;
    private final String database;
    private final String topicPrefix;
    private final String databasePort;
    private final String schemaIncludeList;
    private final String tableIncludeList;
    private final String offsetStorageHost;
    private final int offsetStoragePort;
    private final String offsetStorageDatabase;
    private final String offsetStorageUser;
    private final String offsetStoragePassword;
    private final CdcFenixProcessor cdcFenixProcessor;

    public PostgresDebeziumRoute(
            final String host, final String username,
            final String password, final String database, final String topicPrefix,
            final String databasePort, final String schemaIncludeList, final String tableIncludeList,
            final String offsetStorageHost, final int offsetStoragePort,
            final String offsetStorageDatabase, final String offsetStorageUser, final String offsetStoragePassword,
            final CdcFenixProcessor cdcFenixProcessor) {

        this.host = host;
        this.username = username;
        this.password = password;
        this.database = database;
        this.topicPrefix = topicPrefix;
        this.databasePort = databasePort;
        this.schemaIncludeList = schemaIncludeList;
        this.tableIncludeList = tableIncludeList;
        this.offsetStorageHost = offsetStorageHost;
        this.offsetStoragePort = offsetStoragePort;
        this.offsetStorageDatabase = offsetStorageDatabase;
        this.offsetStorageUser = offsetStorageUser;
        this.offsetStoragePassword = offsetStoragePassword;
        this.cdcFenixProcessor = cdcFenixProcessor;
    }

    @Override
    public void configure() {
        // Build JDBC URL for offset storage
        val offsetJdbcUrl = String.format("jdbc:postgresql://%s:%d/%s", offsetStorageHost, offsetStoragePort, offsetStorageDatabase);

        val routeConfig = String.format("""
                        debezium-postgres:dbz-postgres?databaseHostName=%s&databaseUser=%s&databasePassword=%s&databaseDbname=%s&pluginName=pgoutput&topicPrefix=%s&databasePort=%s&snapshotMode=never&schemaIncludeList=%s&tableIncludeList=%s&offsetStorage=io.debezium.storage.jdbc.offset.JdbcOffsetBackingStore&additionalProperties.offset.storage.jdbc.connection.url=%s&additionalProperties.offset.storage.jdbc.connection.user=%s&additionalProperties.offset.storage.jdbc.connection.password=%s&additionalProperties.offset.storage.jdbc.table.name=debezium_postgres_offsets&additionalProperties.offset.storage=io.debezium.storage.jdbc.offset.JdbcOffsetBackingStore""",
                host, username, password, database, topicPrefix, databasePort, schemaIncludeList, tableIncludeList,
                offsetJdbcUrl, offsetStorageUser, offsetStoragePassword);

        from(routeConfig)
                .routeId("cdc-postgres-route")
                .process(cdcFenixProcessor);
    }
}
