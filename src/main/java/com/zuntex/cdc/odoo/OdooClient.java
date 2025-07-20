package com.zuntex.cdc.odoo;

import com.zuntex.cdc.model.Bom;
import com.zuntex.cdc.model.BomLine;
import com.zuntex.cdc.model.Product;
import com.zuntex.cdc.utils.PojoConverter;
import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;

import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OdooClient {

    public static final String CREATE = "create";
    private final String url;
    private final String db;
    private final String token;
    
    private Long uid; // User ID after authentication
    private XmlRpcClient objectClient;

    public OdooClient(final String url, final String db,
                      final String token) {
        this.url = url;
        this.db = db;
        this.token = token;
    }

    public void connect() throws Exception {
        XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
        config.setServerURL(URI.create(url + "/xmlrpc/2/common").toURL());
        XmlRpcClient common = new XmlRpcClient();
        common.setConfig(config);

        HashMap<String, Object> context = new HashMap<>();
        context.put("api_key", token);

        this.uid = (Long) common.execute("authenticate", new Object[]{db, "", "", context});

        XmlRpcClientConfigImpl objectConfig = new XmlRpcClientConfigImpl();
        objectConfig.setServerURL(URI.create(url + "/xmlrpc/2/object").toURL());
        objectClient = new XmlRpcClient();
        objectClient.setConfig(objectConfig);
    }

    public Long createBom(Bom bom) throws Exception {
        Map<String, Object> bomData = PojoConverter.convertToMap(bom);
        return (Long) execute( "mrp.bom", CREATE, Collections.singletonList(bomData));
    }

    public Long createBomLine(BomLine bomLine) throws Exception {
        Map<String, Object> bomLineData = PojoConverter.convertToMap(bomLine);
        return (Long) execute("mrp.bom.line", CREATE, Collections.singletonList(bomLineData));
    }

    public Long createProduct(Product product) throws Exception {
        Map<String, Object> productData = PojoConverter.convertToMap(product);
        return (Long) execute("product.product", CREATE, Collections.singletonList(productData));
    }

    public String searchProductTemplate(String name) throws Exception {
        List<?> result = (List<?>) execute("product.template", "search_read",
                Arrays.asList(Collections.singletonMap("name", name), Collections.singletonMap("fields", List.of("id"))));
        if (result.isEmpty()) {
            return null;
        }
        Map<?, ?> product = (Map<?, ?>) result.getFirst();
        return product.get("id").toString();
    }

    private Object execute(String model, String method, List<?> args) throws Exception {
        return objectClient.execute("execute_kw", Arrays.asList(db, uid, token, model, method, args));
    }
}
