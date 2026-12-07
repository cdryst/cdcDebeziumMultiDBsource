package com.apparel.cdc.route;

import lombok.val;
import org.apache.camel.builder.RouteBuilder;

public class MssqlDebeziumRoute extends RouteBuilder {

    private final String host;
    private final String instance;
    private final String username;
    private final String password;
    private final String database;
    private final String topicPrefix;
    private final String databasePort;
    private final String tableIncludeList;
    private final String offsetStorageHost;
    private final int offsetStoragePort;
    private final String offsetStorageDatabase;
    private final String offsetStorageUser;
    private final String offsetStoragePassword;
    private final CdcSistemasIntegradosProcessor cdcSistemasIntegradosProcessor;

    public MssqlDebeziumRoute(
            final String host, final String instance, final String username,
            final String password, final String database, final String topicPrefix,
            final String databasePort, final String tableIncludeList,
            final String offsetStorageHost, final int offsetStoragePort,
            final String offsetStorageDatabase, final String offsetStorageUser, final String offsetStoragePassword,
            final CdcSistemasIntegradosProcessor cdcSistemasIntegradosProcessor) {

        this.host = host;
        this.instance = instance;
        this.username = username;
        this.password = password;
        this.database = database;
        this.topicPrefix = topicPrefix;
        this.databasePort = databasePort;
        this.tableIncludeList = tableIncludeList;
        this.offsetStorageHost = offsetStorageHost;
        this.offsetStoragePort = offsetStoragePort;
        this.offsetStorageDatabase = offsetStorageDatabase;
        this.offsetStorageUser = offsetStorageUser;
        this.offsetStoragePassword = offsetStoragePassword;
        this.cdcSistemasIntegradosProcessor = cdcSistemasIntegradosProcessor;
    }

    @Override
    public void configure() {
        // Build JDBC URL for offset storage
        val offsetJdbcUrl = String.format("jdbc:postgresql://%s:%d/%s", offsetStorageHost, offsetStoragePort, offsetStorageDatabase);

        val routeConfig = String.format("""                      
                        debezium-sqlserver:dbz-sqlserver?databaseHostname=%s&databaseInstance=%s&databaseUser=%s&databasePassword=%s&databaseNames=%s&topicPrefix=%s&databasePort=%s&tableIncludeList=%s&snapshotMode=schema_only&offsetStorage=io.debezium.storage.jdbc.offset.JdbcOffsetBackingStore&additionalProperties.offset.storage.jdbc.connection.url=%s&additionalProperties.offset.storage.jdbc.connection.user=%s&additionalProperties.offset.storage.jdbc.connection.password=%s&additionalProperties.offset.storage.jdbc.table.name=debezium_mssql_offsets&additionalProperties.offset.storage=io.debezium.storage.jdbc.offset.JdbcOffsetBackingStore&additionalProperties.database.encrypt=false&additionalProperties.database.disableClr=true&additionalProperties.database.trustServerCertificate=true&schemaHistoryInternal=io.debezium.storage.file.history.FileSchemaHistory&additionalProperties.schema.history.internal.file.filename=/tmp/debezium-mssql-schema-history.dat&includeSchemaChanges=false&tombstonesOnDelete=false""",
                host, instance, username, password, database, topicPrefix, databasePort, tableIncludeList,
                offsetJdbcUrl, offsetStorageUser, offsetStoragePassword);

        from(routeConfig)
                .routeId("cdc-mssql-route")
                .process(cdcSistemasIntegradosProcessor);
    }
}