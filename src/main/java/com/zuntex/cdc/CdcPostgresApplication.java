package com.zuntex.cdc;


import java.util.Map;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Component;

@SpringBootApplication
public class CdcPostgresApplication {

	public static void main(String[] args) {
		SpringApplication.run(CdcPostgresApplication.class, args);
	}
	
	@Component
	class DebeziumRoute extends RouteBuilder{
		
		private String offsetStorageFileName = "C:\\Users\\OCabrera\\eclipse-workspace\\cdc\\offset.dat";
		private String host = "192.168.70.91";
		private String username = "postgres";
		private String password = "ZunteX2025";
		private String db = "costing";
		
		//private String host = "fnxdb.cjifgcdrnumm.us-east-2.rds.amazonaws.com";
		//private String username = "postgres";
		//private String password = "zuntex365apparel!";
		//private String db = "costing";
		
		
		@Override
		public void configure() throws Exception {
			
			from("debezium-postgres:dbz-postgres?offsetStorageFileName="+offsetStorageFileName 
					+"&databaseHostName="+host
					+"&databaseUser="+username
					+"&databasePassword="+password
					+"&databaseDbname="+db
					+"&pluginName=pgoutput"
					+"&topicPrefix=costing"
					+"&databasePort=5432"
					+"&snapshotMode=never"
					+"&"+ getParameter())			
			.routeId("cdc-postgres-route")
			.log("EVENTO DEBEZIUM: ${body}")
			.log("Tabla detectada: ${headers.CamelDebeziumSourceMetadata[table]}")
			.process(new CdcProcessor());
			
		}

		private String getParameter() {
			return "schemaIncludeList=public"
				 + "&tableIncludeList=public.clients_client,public.materials_materialp";   //schemaWhiteList, schemaExcludeList(schemaBlackList)
		}		
		
	}

}
