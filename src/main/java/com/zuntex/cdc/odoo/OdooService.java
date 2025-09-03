package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.odoo.BomStructure.LMItem;
import com.zuntex.cdc.odoo.BomStructure.Line;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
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
		      "product.product", 
		      "search_read", 
		      [
		        [
		          ["default_code", "=", "%s"],
		          ["company_id", "=", %s]
		        ]
		      ],
		      {
		        "fields": ["id"]
		      }
		    ]
		  },
		  "id": "%s"
		}
        """.formatted(this.DB, this.UID, this.TOKEN, filterValue, this.COMPANY_MANUFACTURA,requestId);
        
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
		          "parent_id": 4,
		          "company_id": %s
		        }
		      ]
		    ]
		  },
		  "id": "%s"
		}
        """.formatted(this.DB, this.UID, this.TOKEN, value, this.COMPANY_MANUFACTURA ,requestId);
       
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
                        [
        		                ["name", "ilike", "%s"],
        		                ["company_id", "=", %s]
        		        ]
                    ],
                    { "fields": ["id", "name"], "limit": 1 }
                ]
            },
            "id": "%s"
        }
        """.formatted(this.DB, this.UID, this.TOKEN, filterValue, this.COMPANY_MANUFACTURA ,requestId);
       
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
		          ["name", "ilike", "%s"],
		          ["company_id", "=", %s]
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
        """.formatted(this.DB, this.UID, this.TOKEN, filterValue, this.COMPANY_MANUFACTURA ,requestId);
        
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
		          "supplier_rank": 1,
		          "company_id": %s
		        }
		      ]
		    ]
		  },
		  "id": "%s"
		}
        """.formatted(this.DB, this.UID, this.TOKEN, name, this.COMPANY_MANUFACTURA ,requestId);
       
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
	          ["name", "ilike", "%s"],
	          ["company_id", "=", %s]             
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
    """.formatted(this.DB, this.UID, this.TOKEN, filterValue, this.COMPANY_MANUFACTURA ,requestId);
   
    return executeOdooRequest(payload, requestId);
}

public Integer searchVariantMaterialId(String filterValue) throws IOException {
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
	      "product.attribute",
	      "search_read",
	      [
	        [
	          ["name", "ilike", "%s"]
	        ]
	      ],
	      {"fields": ["id", "name"], "limit": 1}
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, filterValue, requestId);
   
    return executeOdooRequest(payload, requestId);
}

public Integer searchIdValueVariant(String filterValue, String idVariant) throws IOException {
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
	      "product.attribute.value",
	      "search_read",
	      [
	        [
	          ["name", "=", "%s"],
	          ["attribute_id", "=", %s]
	        ]
	      ],
	      {"fields": ["id", "name"], "limit": 1}
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, filterValue, idVariant , requestId);
   
    return executeOdooRequest(payload, requestId);
}

public Integer newVariantMaterial(String name, String idAttribute) throws Exception {
	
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
	      "product.attribute.value",
	      "create",
	      [
	        {
	          "name": "%s",
	          "attribute_id": %s
	        }
	      ]
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, name, idAttribute, requestId);
   
    return executeOdooRequest(payload, requestId); 
}

public Integer newProductoTerminado(String name, String idAttSize, String arraySize, String idAttColor, String arrayColor) throws Exception {
	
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
	          "categ_id": 5,
	          "uom_id": 1,
	          "company_id": %s,
	          "attribute_line_ids": [
	            [
	              0,
	              0,
	              {
	                "attribute_id": %s,
	                "value_ids": [[6, 0, %s]]
	              }
	            ],
	            [
	              0,
	              0,
	              {
	                "attribute_id": %s,
	                "value_ids": [[6, 0, %s]]
	              }
	            ]
	          ]
	        }
	      ]
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, name, this.COMPANY_MANUFACTURA ,idAttSize, arraySize, idAttColor, arrayColor ,requestId);
   
    //System.err.println(payload);
    
   // return 0;
    return executeOdooRequest(payload, requestId); 
}

public String searchIdProductVariant(String idProductTemplate, String idSize, String idColor) throws IOException {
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
	      "product.template.attribute.value",
	      "search_read",
	      [
	        [
	          ["product_tmpl_id", "=", %s],
	          ["product_attribute_value_id", "in", [%s, %s]]
	        ]
	      ],
	      {
	        "fields": ["id", "product_attribute_value_id"]
	      }
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, idProductTemplate, idSize, idColor, requestId);
    
    //System.out.println(payload);
   
    //return 0;
    return executeOdooRequestGetResult(payload, requestId);
}

public Integer searchIdProductoTerminadoVariante(String idSize, String idColor) throws IOException {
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
	      "product.product",
	      "search_read",
	      [
	        [
	          ["product_template_attribute_value_ids", "in", [%s]],
	          ["product_template_attribute_value_ids", "in", [%s]],
	          ["company_id", "=", %s]
	        ]
	      ],
	      {
	        "fields": ["id", "partner_ref"],
	        "limit": 1
	      }
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, idSize, idColor, this.COMPANY_MANUFACTURA ,requestId);
   
    return executeOdooRequest(payload, requestId);
}

public Integer newBOM(String idProduct, String idProductTempl, String lineBOM) throws Exception {
	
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
	      "mrp.bom",
	      "create",
	      [
	        {
	          "product_id": %s,
	          "product_tmpl_id": %s,
	          "product_qty": 1.0,
	          "bom_line_ids": %s,
	          "company_id": %s
	        }
	      ]
	    ]
	  },
	  "id": "%s"
	}
    """.formatted(this.DB, this.UID, this.TOKEN, idProduct, idProductTempl, lineBOM, this.COMPANY_MANUFACTURA ,requestId);
   
    //System.err.println(payload);
    
    //return 0;
    return executeOdooRequest(payload, requestId); 
}
    
public void bomHeader(String input) throws JsonProcessingException {

		var objectMapper = new ObjectMapper();
		objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    	var root = objectMapper.readValue(input, CdcBom.class);
 
    	Integer unidadMedida = 0;
    	Integer idMaterialOdoo = 0;
    	Integer idCategoriaHilo = 0;
    	Integer idProveedor = 0;
    	
    	Integer idVarianteSize = 0;
    	Integer idVarianteColor = 0;
    	
    	Integer idAtributeSize = 0;
    	Integer idAtributeColor = 0;
    	
    	List<Integer> idsSize = new ArrayList<>();
		List<Integer> idsColor = new ArrayList<>();
		
	
		BomStructure bomStruct = new BomStructure();
		List<LMItem> lmList = new ArrayList<>();
		List<Line> lineasBOM = new ArrayList<>();
		LMItem item = new LMItem();
		
		try {
			idAtributeSize = this.searchVariantMaterialId("size");
			idAtributeColor = this.searchVariantMaterialId("color");
		}catch(Exception e) {
			e.printStackTrace();
		}
    	    	
    	for (ColorVariant cv : root.style.colors) {
    		
    		idVarianteSize = 0;
    		idVarianteColor = 0;
    		lineasBOM = new ArrayList<>();
    	
    		try {
	    		
	    		
	    		idVarianteSize = this.searchIdValueVariant(cv.size, idAtributeSize.toString());
	    		idVarianteColor = this.searchIdValueVariant(cv.color, idAtributeColor.toString());
	    		
	    		if(idVarianteSize == null || idVarianteSize.intValue() == 0) {
	    			idVarianteSize = this.newVariantMaterial(cv.size, idAtributeSize.toString());
	    		}
	    		if(idVarianteColor == null || idVarianteColor.intValue() == 0) {
	    			idVarianteColor = this.newVariantMaterial(cv.color,idAtributeColor.toString());
	    		}
	    		
	    		idsSize.add(idVarianteSize);
	    		idsColor.add(idVarianteColor);
	    		
	    		item = new LMItem();
        		item.setIdSize(idVarianteSize.toString());
        		item.setIdColor(idVarianteColor.toString());
	    		
    		}catch(Exception ex) {
    			ex.printStackTrace();
    		}
    		    		
    		if (cv.bom != null && cv.bom.type != null && cv.bom.type.name.equals("THREAD")) {
    			if (cv.bom.type.lines != null) {
                    for (BomLine line : cv.bom.type.lines) {
                    	
                    	unidadMedida = 0;
                    	idMaterialOdoo = 0;
                    	idCategoriaHilo = 0;
                    	idProveedor = 0;
                        
                        try {
                        	idMaterialOdoo = this.searchMaterialByCode(line.code);
                        	if(idMaterialOdoo != null && idMaterialOdoo > 0 ) {
                        		// registro existente
                        		
                        		idProveedor = this.searchSupplier(line.proveedor);
                        		idCategoriaHilo = this.searchCategoryThread(line.masterId); 

                        	}
                        	else {
                        		// registro nuevo
                        		idCategoriaHilo = this.searchCategoryThread(line.masterId);                        		
                        		if(idCategoriaHilo == null || idCategoriaHilo.intValue() == 0) {
                        			
										idCategoriaHilo = this.newCategoryThread(line.masterId);
                        		}
                        		
                        		idProveedor = this.searchSupplier(line.proveedor);
                        		if(idProveedor == null || idProveedor.intValue() == 0) {
                        			
									idProveedor = this.newProveedor(line.proveedor);
                        		}
                        		
                        		unidadMedida = this.searchUnidadMedida(line.measure);
                        		     		
                        		idMaterialOdoo = this.newMaterialHilo(line.description, unidadMedida, idCategoriaHilo, line.code, this.COMPANY_MANUFACTURA, idProveedor);
                        		
                        	}
                        	                    		
                    		Line linea = new Line();
                    		linea.setIdMaterial(idMaterialOdoo.toString());
                    		linea.setQty(line.qty);
                    		
                    		lineasBOM.add(linea);
                    		
                    		
                        	
						} catch (Exception e) {							
							e.printStackTrace();
						}
                        
                    }
                }
    		}
    		
    		item.setLines(lineasBOM);
    		
    		lmList.add(item);
    		
    		bomStruct.setLM(lmList);
    	}
		
		try {
			
			Integer idProductTemplate = this.newProductoTerminado(root.customer.name+" "+root.style.name,
									  idAtributeSize.toString(), 
									  idsSize.toString(), 
									  idAtributeColor.toString(), 
									  idsColor.toString());
			
			//Integer idProductTemplate = 105562;
			
			// Serializar
			
		this.iterateBomStructure(idProductTemplate, bomStruct);
		
		}catch(Exception e) {
			e.printStackTrace();
		}
}

public void iterateBomStructure(Integer idProductTemplate, BomStructure bom) throws Exception {
    if (bom.getLM() == null) return;
    
    // Serializar a JSON
    //ObjectMapper mapper = new ObjectMapper();
    //String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bom);
    //System.out.println(json);

    for (BomStructure.LMItem lmItem : bom.getLM()) {
    	
    	StringBuilder sb = new StringBuilder();
    	sb.append("[\n");
    	
        //System.out.println("idColor: " + lmItem.getIdColor());
        //System.out.println("idSize: " + lmItem.getIdSize());
        
        String result = this.searchIdProductVariant(idProductTemplate.toString(), lmItem.getIdSize() , lmItem.getIdColor());
		String[] ids = getIdsProductVariant(result);
		Integer idProductTerminadoVariant = this.searchIdProductoTerminadoVariante(ids[0],ids[1]);
		//System.out.println(idProductTerminadoVariant);

        if (lmItem.getLines() != null) {
        	int i = 0;
            for (BomStructure.Line line : lmItem.getLines()) {
                //System.out.println("  idMaterial: " + line.getIdMaterial());
                //System.out.println("  qty: " + line.getQty());
                sb.append(buildBomLine(line.getIdMaterial(), line.getQty()));
                if(i < lmItem.getLines().size() -1)
                	sb.append(",\n");
                i++;
            }
            
            sb.append("\n]");
        }
        this.newBOM(idProductTerminadoVariant.toString(), idProductTemplate.toString(), sb.toString());
        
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
                if (result.isArray() && result.size() > 0 ) {
                	System.out.println("BODY: \n"+payload+"RESULT: \n"+root.toPrettyString());
                    return result.get(0).get("id").asInt();
                }else {
                	if((result != null && result.toString() != "" )) {
                		System.out.println("BODY: \n"+payload+"RESULT: \n"+root.toPrettyString());
                		return result.asInt();
                	}
                }
            }
        }
        return null;
    }

private String executeOdooRequestGetResult(String payload, String requestId) throws IOException {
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
    }catch(Exception e) {
    	e.printStackTrace();
    }

    // Parsear respuesta JSON
    ObjectMapper mapper = new ObjectMapper();
    JsonNode root = mapper.readTree(response.toString());
    
    //System.out.println(root.toString());

    if (root.has("id") && root.get("id").asText().equals(requestId)) {
        if (root.has("result")) {
        	System.out.println("BODY: \n"+payload+"RESULT: \n"+root.toPrettyString());
            return root.toString();
        }
    }
    return null;
}

public static String[] getIdsProductVariant(String jsonString) throws IOException {
    ObjectMapper mapper = new ObjectMapper();
    JsonNode root = mapper.readTree(jsonString);

    List<String> ids = new ArrayList<>();

    JsonNode resultArray = root.path("result");
    if (resultArray.isArray()) {
        for (JsonNode item : resultArray) {
            JsonNode idNode = item.path("id");
            if (!idNode.isMissingNode()) {
                ids.add(idNode.asText());  // Guardamos como String
            }
        }
    }

    return ids.toArray(new String[0]);  // Convertimos la lista a arreglo de String
}

public static String buildBomLine(String productId, BigDecimal productQty) {
    return "[\n" +
            "  0,\n" +
            "  0,\n" +
            "  {\n" +
            "    \"product_id\": " + productId + ",\n" +
            "    \"product_qty\": " + productQty + "\n" +
            "  }\n" +
            "]";
}

}
