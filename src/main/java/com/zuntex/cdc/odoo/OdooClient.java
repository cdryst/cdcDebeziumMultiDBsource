package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.odoo.model.Bom;
import com.zuntex.cdc.odoo.model.Category;
import com.zuntex.cdc.odoo.model.ProductAttribute;
import com.zuntex.cdc.odoo.model.ProductAttributeValue;
import com.zuntex.cdc.odoo.model.ProductProduct;
import com.zuntex.cdc.odoo.model.ProductTemplate;
import com.zuntex.cdc.odoo.model.ResPartner;
import com.zuntex.cdc.odoo.model.UnitOfMeasure;
import com.zuntex.cdc.utils.PojoConverter;
import lombok.val;
import org.apache.xmlrpc.XmlRpcException;
import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;
import org.springframework.util.CollectionUtils;

import java.net.MalformedURLException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OdooClient {

    private static final String CREATE = "create";
    private static final String SEARCH_READ = "search_read";
    public static final String ILIKE = "ilike";
    public static final String NAME = "name";
    public static final String ID = "id";
    public static final String FIELDS = "fields";
    public static final String LIMIT = "limit";
    public static final String PRODUCT_CATEGORY = "product.category";
    public static final String COMPANY_ID = "company_id";
    public static final String EQUALS = "=";
    public static final String PRODUCT_TEMPLATE = "product.template";
    public static final String PRODUCT_PRODUCT = "product.product";
    public static final String PRODUCT_TEMPLATE_ATTRIBUTE_VALUE_IDS = "product_template_attribute_value_ids";
    public static final String PRODUCT_TMPL_ID = "product_tmpl_id";
    public static final String PRODUCT_ID = "product_id";
    public static final String IN = "in";
    private final String url;
    private final String db;
    private final String token;
    private final String username;

    private Integer uid; // User ID after authentication
    private XmlRpcClient objectClient;

    private final ObjectMapper objectMapper;

    public OdooClient(final String url, final String db,
                      final String token, final String username) {
        this.url = url;
        this.db = db;
        this.token = token;
        this.username = username;

        connect();

        objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    private void connect() {
        val config = new XmlRpcClientConfigImpl();

        try {
            config.setServerURL(URI.create(url + "/xmlrpc/2/common").toURL());
        } catch (MalformedURLException e) {
            throw new RuntimeException("Invalid Odoo URL", e);
        }

        val common = new XmlRpcClient();
        common.setConfig(config);

        try {
            this.uid = (Integer) common.execute(config, "authenticate", Arrays.asList(db, username, token, Map.of()));

        } catch (XmlRpcException e) {
            throw new RuntimeException(e);
        }

        val objectConfig = new XmlRpcClientConfigImpl();
        try {
            objectConfig.setServerURL(URI.create(url + "/xmlrpc/2/object").toURL());
        } catch (MalformedURLException e) {
            throw new RuntimeException(e);
        }
        objectClient = new XmlRpcClient();
        objectClient.setConfig(objectConfig);
    }

    public Integer createBom(Bom bom) throws Exception {
        Map<String, Object> bomData = PojoConverter.convertToMap(bom);
        return (Integer) execute("mrp.bom", CREATE, Collections.singletonList(bomData));
    }

    public Integer createCategory(Category category) throws Exception {
        Map<String, Object> categoryData = PojoConverter.convertToMap(category);
        return (Integer) execute(PRODUCT_CATEGORY, CREATE, Collections.singletonList(categoryData));
    }


    public ProductAttributeValue searchProductAttributeValueByNameAndAttributeId(String name, Integer attributeId) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val nameFilter = Arrays.asList(NAME, EQUALS, name);
        val attributeFilter = Arrays.asList("attribute_id", EQUALS, attributeId);
        domain.add(nameFilter);
        domain.add(attributeFilter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, "product.attribute.value");
        val first = (Map<?, ?>) result.getFirst();
        return objectMapper.convertValue(first, ProductAttributeValue.class);
    }

    public ProductAttribute searchProductAttributeByName(String name) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val filter = Arrays.asList(NAME, EQUALS, name);
        domain.add(filter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, "product.attribute");
        val first = (Map<?, ?>) result.getFirst();
        return objectMapper.convertValue(first, ProductAttribute.class);
    }

    public Category searchCategoryByNameAndCompanyId(String name, Integer companyId) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val nameFilter = Arrays.asList(NAME, ILIKE, name);
        val companyFilter = Arrays.asList(COMPANY_ID, EQUALS, companyId);
        domain.add(companyFilter);
        domain.add(nameFilter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, PRODUCT_CATEGORY);
        val product = (Map<?, ?>) result.getFirst();
        return objectMapper.convertValue(product, Category.class);
    }

    private List<?> performSearch(ArrayList<List<?>> domain, Map<String, Object> context, String model) {
        // Extract fields and limit from context
        List<String> fields = (List<String>) context.get(FIELDS);
        Integer limit = (Integer) context.get(LIMIT);

        // Build args properly for Odoo API: domain, fields, offset, limit, order
        List<Object> args = new ArrayList<>();
        args.add(domain);
        args.add(fields);
        args.add(0); // offset
        args.add(limit != null ? limit : 0); // limit
        args.add(""); // order

        Object result;
        try {
            result = execute(model, SEARCH_READ, args);
        } catch (XmlRpcException e) {
            return Collections.emptyList();
        }

        List<?> resultList;
        if (result instanceof Object[]) {
            resultList = Arrays.asList((Object[]) result);
        } else if (result instanceof List) {
            resultList = (List<?>) result;
        } else {
            return Collections.emptyList();
        }

        if (resultList.isEmpty()) {
            return Collections.emptyList();
        }
        return resultList;
    }


    private Object execute(String model, String method, List<?> args) throws XmlRpcException {
        return objectClient.execute("execute_kw", Arrays.asList(db, uid, token, model, method, args));
    }


    public Integer createProductAttributeValue(ProductAttributeValue attributeValue) throws IllegalAccessException, XmlRpcException {
        Map<String, Object> attributeValueData = PojoConverter.convertToMap(attributeValue);
        return (Integer) execute("product.attribute.value", CREATE, Collections.singletonList(attributeValueData));
    }

    public ProductProduct searchProductByDefaultCodeAndCompanyId(String filterValue, Integer companyId) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val filter = Arrays.asList("default_code", EQUALS, filterValue);
        val companyFilter = Arrays.asList(COMPANY_ID, EQUALS, companyId);
        domain.add(filter);
        domain.add(companyFilter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, PRODUCT_PRODUCT);
        val first = (Map<?, ?>) result.getFirst();
        return objectMapper.convertValue(first, ProductProduct.class);
    }

    public ResPartner searchSupplierByNameAndCompanyId(String filterValue, Integer companyId) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val filter = Arrays.asList(NAME, ILIKE, filterValue);
        val supplierFilter = Arrays.asList("supplier_rank", ">", 0);
        val companyFilter = Arrays.asList(COMPANY_ID, EQUALS, companyId);
        domain.add(filter);
        domain.add(supplierFilter);
        domain.add(companyFilter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, "res.partner");
        val first = (Map<?, ?>) result.getFirst();
        return objectMapper.convertValue(first, ResPartner.class);
    }

    public Integer createResPartner(ResPartner partner) throws IllegalAccessException, XmlRpcException {
        Map<String, Object> partnerData = PojoConverter.convertToMap(partner);
        return (Integer) execute("res.partner", CREATE, Collections.singletonList(partnerData));
    }

    public UnitOfMeasure searchUomByNameAndCompanyId(String filterValue, Integer companyId) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val filter = Arrays.asList(NAME, ILIKE, filterValue);
        val companyFilter = Arrays.asList(COMPANY_ID, EQUALS, companyId);
        domain.add(companyFilter);
        domain.add(filter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, "uom.uom");
        val first = (Map<?, ?>) result.getFirst();
        return objectMapper.convertValue(first, UnitOfMeasure.class);
    }

    public Integer createProductTemplate(ProductTemplate product) throws IllegalAccessException, XmlRpcException {
        Map<String, Object> productData = PojoConverter.convertToMap(product);
        return (Integer) execute(PRODUCT_TEMPLATE, CREATE, Collections.singletonList(productData));
    }

    public Integer createProductProduct(ProductProduct product) throws IllegalAccessException, XmlRpcException {
        Map<String, Object> productData = PojoConverter.convertToMap(product);
        return (Integer) execute(PRODUCT_PRODUCT, CREATE, Collections.singletonList(productData));
    }

    public ProductTemplate searchProductTemplateByNameAndCompanyId(String name, Integer companyId) {
        val domain = new ArrayList<List<?>>();
        domain.add(Arrays.asList(COMPANY_ID, EQUALS, companyId));
        domain.add(Arrays.asList(NAME, EQUALS, name));

        val context = Map.of(
                FIELDS, Arrays.asList(ID, NAME),
                LIMIT, 1
        );

        val results = performSearch(domain, context, PRODUCT_TEMPLATE);
        if (results.isEmpty()) return null;
        val first = (Map<?, ?>) results.getFirst();
        return objectMapper.convertValue(first, ProductTemplate.class);
    }

    public ProductProduct searchByProductTemplateIdAndSizeAndColor(Integer productTemplateId, List<Integer> tallaValueIds, List<Integer> colorValueIds, Integer companyId) {

        val domain = new ArrayList<List<?>>();
        domain.add(Arrays.asList(COMPANY_ID, EQUALS, companyId));
        domain.add(Arrays.asList(PRODUCT_TMPL_ID, EQUALS, productTemplateId));
        domain.add(Arrays.asList(PRODUCT_TEMPLATE_ATTRIBUTE_VALUE_IDS, IN, tallaValueIds));
        domain.add(Arrays.asList(PRODUCT_TEMPLATE_ATTRIBUTE_VALUE_IDS, IN, colorValueIds));

        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, "partner_ref"));
        context.put(LIMIT, 1);

        val results = performSearch(domain, context, PRODUCT_PRODUCT);

        if (CollectionUtils.isEmpty(results)) {
            return null;
        }

        return objectMapper.convertValue(results, ProductProduct.class);
    }

    public Bom searchBomByProductTemplateIdAndProductIdAndCompanyId(Integer productTemplateId, Integer productId, Integer factoryId) {
        val domain = new ArrayList<List<?>>();
        domain.add(Arrays.asList(PRODUCT_TMPL_ID, EQUALS, productTemplateId));
        domain.add(Arrays.asList(PRODUCT_ID, EQUALS, productId));
        domain.add(Arrays.asList(COMPANY_ID, EQUALS, factoryId));

        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, PRODUCT_TMPL_ID));
        context.put(LIMIT, 1);

        val results = performSearch(domain, context, "mrp.bom");
        val first = (Map<?, ?>) results.getFirst();
        return objectMapper.convertValue(first, Bom.class);
    }
}
