package com.zuntex.cdc.config;

import org.apache.xmlrpc.client.XmlRpcClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.zuntex.cdc.odoo.OdooClient;
import com.zuntex.cdc.route.CdcProcessor;
import com.zuntex.cdc.route.DebeziumRoute;

@Configuration
public class RouteConfig {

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

    @Value("${odoo.url}")
    private String odooUrl;

    @Value("${odoo.db}")
    private String odooDb;

    @Value("${odoo.token}")
    private String odooToken;

    @Bean
    public OdooClient odooClient() {
        return new OdooClient(odooUrl, odooDb, odooToken);
    }

    @Bean 
    public DebeziumRoute debeziumRoute(CdcProcessor cdcProcessor) {
    	
        return new DebeziumRoute(offsetStorageFileName, host, username, password, db, topicPrefix, databasePort, schemaIncludeList, tableIncludeList, cdcProcessor);
    }

    @Bean
    public CdcProcessor cdcProcessor() {
        return new CdcProcessor();
    }
}