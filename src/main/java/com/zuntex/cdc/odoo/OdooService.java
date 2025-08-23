package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.odoo.CdcParser.BomLine;
import com.zuntex.cdc.odoo.CdcParser.ColorVariant;
import com.zuntex.cdc.odoo.CdcParser.RootPayload;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;


public class OdooService {
	
	
	private String ODOO_BASE_URL;
	private String DB;
	private String UID;
	private String TOKEN;
	private String COMPANY_MANUFACTURA;
	private String COMPANY_COMERCIAL;
	
    public OdooService(String token, String uid, String db, String odoo_url, String companyManufactura, String companyComercial) {
    	
    	this.TOKEN = token;
    	this.UID = uid;
    	this.DB = db;
    	this.ODOO_BASE_URL = odoo_url;
    	this.COMPANY_MANUFACTURA = companyManufactura;
    	this.COMPANY_COMERCIAL = companyComercial;
    	
    }
    
    public Integer searchMaterialByCode(String filterValue) throws IOException {
    	
    	String requestId = UUID.randomUUID().toString();
        // Construir payload JSON
        String payload = """
        {
		  "jsonrpc": "2.0",
		  "method": "call",
		  "params": {
		    "service": "object",
		    "method": "execute_kw",
		    "args": [
		      "%s", 
		       %s, 
		      "%s", 
		      "product.template", 
		      "search_read", 
		      [
		        [
		          ["default_code", "=", "%s"]
		        ]
		      ],
		      {
		        "fields": ["id"]
		      }
		    ]
		  },
		  "id": "%s"
		}
        """.formatted(this.DB, this.UID, this.TOKEN, filterValue,requestId);
        
        return executeOdooRequest(payload, requestId);
    }
    
    
    public Integer newCategoryThread(String value) throws Exception {
    	
    	String requestId = UUID.randomUUID().toString();
    	
    	// Construir payload JSON
        String payload = """
        {
		  "jsonrpc": "2.0",
		  "method": "call",
		  "params": {
		    "service": "object",
		    "method": "execute_kw",
		    "args": [
		      "%s",
               %s,
              "%s",
		      "product.category",
		      "create",
		      [
		        {
		          "name": "%s",
		          "parent_id": 4
		        }
		      ]
		    ]
		  },
		  "id": "%s"
		}
        """.formatted(this.DB, this.UID, this.TOKEN, value, requestId);
       
        return executeOdooRequest(payload, requestId);   
    }
    
    public Integer searchCategoryThread(String filterValue) throws IOException {
        // Construir payload JSON
    	String requestId = UUID.randomUUID().toString();
    	
        String payload = """
        {
            "jsonrpc": "2.0",
            "method": "call",
            "params": {
                "service": "object",
                "method": "execute_kw",
                "args": [
                    "%s",
                    %s,
                    "%s",
                    "product.category",
                    "search_read",
                    [
                        [["name", "ilike", "%s"]]
                    ],
                    { "fields": ["id", "name"], "limit": 1 }
                ]
            },
            "id": "%s"
        }
        """.formatted(this.DB, this.UID, this.TOKEN, filterValue, requestId);
       
        return executeOdooRequest(payload, requestId);
    }
    
    public Integer searchSupplier(String filterValue) throws IOException {
        // Construir payload JSON
    	String requestId = UUID.randomUUID().toString();
    	
        String payload = """
        {
		  "jsonrpc": "2.0",
		  "method": "call",
		  "params": {
		    "service": "object",
		    "method": "execute_kw",
		    "args": [
		      "%s",                                   
		       %s,
		      "%s", 
		      "res.partner",                              
		      "search_read",                              
		      [
		        [
		          ["supplier_rank", ">", 0],
		          ["name", "ilike", "%s"]
		        ]
		      ],
		      {
		        "fields": ["id", "name"],
		        "limit": 1 
		      }
		    ]
		  },
		  "id": "%s"
		}
        """.formatted(this.DB, this.UID, this.TOKEN, filterValue, requestId);
        
        return executeOdooRequest(payload, requestId);
    }
    
public Integer newProveedor(String name) throws Exception {
    	
    	String requestId = UUID.randomUUID().toString();
    	
    	// Construir payload JSON
        String payload = """
        {
		  "jsonrpc": "2.0",
		  "method": "call",
		  "params": {
		    "service": "object",
		    "method": "execute_kw",
		    "args": [
		      "%s",                                  
		       %s,                                         
		      "%s", 
		      "res.partner",                              
		      "create",                                   
		      [
		        {
		          "name": "%s",
		          "supplier_rank": 1
		        }
		      ]
		    ]
		  },
		  "id": "%s"
		}
        """.formatted(this.DB, this.UID, this.TOKEN, name, requestId);
       
        return executeOdooRequest(payload, requestId); 
}

public Integer newMaterialHilo(String name, Integer idUnidadMedida, Integer idCategoria, String codigo, String idCompanyManufactura, Integer idProveedor) throws Exception {
	
	String requestId = UUID.randomUUID().toString();
	
	// Construir payload JSON
    String payload = """
    {
	  "jsonrpc": "2.0",
	  "method": "call",
	  "params": {
	    "service": "object",
	    "method": "execute_kw",
	    "args": [
	      "%s",
	       %s,
	      "%s",
	      "product.template",
	      "create",
	      [
	        {
	          "name": "%s",
	          "type": "consu",
	          "uom_id": %d,
	          "categ_id": %d,
	          "default_code": "%s",
	          "company_id": %s,
	          "seller_ids": [
	            [
	              0, 0,
	              {
	                "partner_id": %d
	              }
	            ]
	          ]
	        }
	      ]
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, name, idUnidadMedida, idCategoria, codigo, idCompanyManufactura, idProveedor ,requestId);
    
    return executeOdooRequest(payload, requestId); 
}

public Integer searchUnidadMedida(String filterValue) throws IOException {
    // Construir payload JSON
	String requestId = UUID.randomUUID().toString();
	
    String payload = """
    {
	  "jsonrpc": "2.0",
	  "method": "call",
	  "params": {
	    "service": "object",
	    "method": "execute_kw",
	    "args": [
	      "%s",                                   
	       %s,                                          
	      "%s",
	      "uom.uom",                                 
	      "search_read",                              
	      [
	        [
	          ["name", "ilike", "%s"]             
	        ]
	      ],
	      {
	        "fields": ["id", "name"],                 
	        "limit": 1                                
	      }
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, filterValue, requestId);
   
    return executeOdooRequest(payload, requestId);
}
    
    public void bomHeader(String input) {
    	
    	RootPayload root = CdcParser.parsePayload(input);
 
    	// product.category id = 5 = Producto Terminado
    	Integer unidadMedida = 0;
    	Integer idMaterialOdoo = 0;
    	Integer idCategoriaHilo = 0;
    	Integer idProveedor = 0;
    	    	
    	for (ColorVariant cv : root.cdcJson.style.colors) {
    		    		
    		if (cv.bom != null && cv.bom.type != null && cv.bom.type.name.toString().equals("THREAD")) {
    			if (cv.bom.type.lines != null) {
                    for (BomLine line : cv.bom.type.lines) {
                        
                        try {
                        	idMaterialOdoo = this.searchMaterialByCode(line.code);
                        	if(idMaterialOdoo != null) {
                        		idProveedor = this.searchSupplier(line.proveedor);
                        		idCategoriaHilo = this.searchCategoryThread(line.masterId); 
                        		System.out.println("Material Existe: "+idMaterialOdoo);
                        		System.out.println("Id Proveedor:"+idProveedor);
                        		System.out.println("Id Categoria:"+idCategoriaHilo);
                        	}
                        	else {
                        		
                        		idCategoriaHilo = this.searchCategoryThread(line.masterId);                        		
                        		if(idCategoriaHilo == null) {
                        			try {
										idCategoriaHilo = this.newCategoryThread(line.masterId);										
									} catch (Exception e) {
										e.printStackTrace();
									}
                        		}
                        		
                        		idProveedor = this.searchSupplier(line.proveedor);
                        		if(idProveedor == null) {
                        			try {
										idProveedor = this.newProveedor(line.proveedor);
									} catch (Exception e) {										
										e.printStackTrace();
									}
                        		}
                        		
                        		unidadMedida = this.searchUnidadMedida(line.measure);
                        		     		
                        		idMaterialOdoo = this.newMaterialHilo(line.description, unidadMedida, idCategoriaHilo, line.code, this.COMPANY_MANUFACTURA, idProveedor);
                        		
                        	}
                        	
                        	
							
						} catch (IOException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (Exception e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
                        
                    }
                }
    		}
    		unidadMedida = 0;
        	idMaterialOdoo = 0;
        	idCategoriaHilo = 0;
        	idProveedor = 0;
    	}
    	
    }
    
    private Integer executeOdooRequest(String payload, String requestId) throws IOException {
        // Conexión HTTP
        URL url = new URL(this.ODOO_BASE_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload.getBytes(StandardCharsets.UTF_8));
        }

        // Leer respuesta
        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
        }

        // Parsear respuesta JSON
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(response.toString());

        if (root.has("id") && root.get("id").asText().equals(requestId)) {
            if (root.has("result")) {
                JsonNode result = root.get("result");
                if (result.isArray() && result.size() > 0) {
                    return result.get(0).get("id").asInt();
                }
            }
        }
        return null;
    }


}
