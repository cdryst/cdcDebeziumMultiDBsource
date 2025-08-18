package com.zuntex.cdc.odoo;

import org.springframework.beans.factory.annotation.Value;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

public class OdooService {
	
	@Value("${odoo.url}")
	private String ODOO_BASE_URL;
	
	@Value("${ODOO_DB}")
	private String DB;
	
	@Value("${ODOO_USERNAME}")
	private String USER;
	
	@Value("${ODOO_PASSWORD}")
	private String PASSWORD;
	
	private final ObjectMapper mapper = new ObjectMapper();
    private String sessionId;
    

    /**
     * Find the value of the 'client' attribute and return the ID. 
     * @param attributeId variant of product
     * @param nameFilter name of client
     * @return
     * @throws Exception
     */
    public Integer searchProductAttributeValues(int attributeId, String nameFilter) throws Exception {
        if (this.sessionId == null) {
            login();
        }

        // Crear body JSON
        Map<String, Object> body = new HashMap<>();
        body.put("jsonrpc", "2.0");
        body.put("method", "call");
        body.put("id", 1);

        Map<String, Object> params = new HashMap<>();
        params.put("model", "product.attribute.value");
        params.put("method", "search_read");

        List<List<Object>> filters = new ArrayList<>();
        filters.add(Arrays.asList("attribute_id", "=", attributeId));
        filters.add(Arrays.asList("name", "ilike", nameFilter));
        params.put("args", Collections.singletonList(filters));

        Map<String, Object> kwargs = new HashMap<>();
        kwargs.put("fields", Arrays.asList("id", "name", "attribute_id"));
        kwargs.put("limit", 1);
        params.put("kwargs", kwargs);

        body.put("params", params);

        // Enviar POST con la cookie de sesión
        String url = ODOO_BASE_URL + "/dataset/call_kw";
        String response = sendPost(url, mapper.writeValueAsString(body), sessionId);

        JsonNode json = mapper.readTree(response);
        JsonNode result = json.path("result");

        if (result.isArray() && result.size() > 0) {
            return result.get(0).path("id").asInt();
        } else {
            
            return null;
        }
    }

    /**
     * Login function to obtain the session ID
     * @throws Exception
     */
    private void login() throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("jsonrpc", "2.0");
        body.put("method", "call");
        body.put("id", 1);

        Map<String, Object> params = new HashMap<>();
        params.put("db", DB);
        params.put("login", USER);
        params.put("password", PASSWORD);
        body.put("params", params);

        String url = ODOO_BASE_URL + "/session/authenticate";
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = mapper.writeValueAsBytes(body);
            os.write(input, 0, input.length);
        }

        // Leer la cookie de sesión del header
        String setCookie = conn.getHeaderField("Set-Cookie");
        if (setCookie != null && setCookie.contains("session_id=")) {
            sessionId = Arrays.stream(setCookie.split(";"))
                    .filter(s -> s.contains("session_id="))
                    .findFirst()
                    .map(s -> s.split("=")[1])
                    .orElse(null);
        } else {
            throw new RuntimeException("No se pudo obtener session_id desde la cookie");
        }

        conn.disconnect();
    }

    private String sendPost(String url, String json, String sessionId) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        if (sessionId != null) {
            conn.setRequestProperty("Cookie", "session_id=" + sessionId);
        }
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(json.getBytes());
            os.flush();
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "utf-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line.trim());
            }
        }

        conn.disconnect();
        return response.toString();
    }

}
