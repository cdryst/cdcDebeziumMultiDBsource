package com.zuntex.cdc.odoo.service;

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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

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
    public static final String PRODUCT_TMPL_ID = "product_tmpl_id";
    public static final String WRITE = "write";
    public static final String ATTRIBUTE_ID = "attribute_id";
    public static final String VALUE_IDS = "value_ids";
    public static final String ATTRIBUTE_LINE_IDS = "attribute_line_ids";
    public static final String IN = "in";
    public static final String PRODUCT_ATTRIBUTE_VALUE = "product.attribute.value";
    public static final String PRODUCT_ATTRIBUTE = "product.attribute";
    public static final String DEFAULT_CODE = "default_code";
    public static final String RES_PARTNER = "res.partner";
    public static final String PRODUCT_TEMPLATE_ATTRIBUTE_LINE = "product.template.attribute.line";
    public static final String PRODUCT_ATTRIBUTE_VALUE_ID = "product_attribute_value_id";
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

    public Bom searchBomByProductIdAndCompanyId(Integer productId, Integer companyId) {
        val domain = new ArrayList<List<?>>();
        val productFilter = Arrays.asList("product_id", EQUALS, productId);
        val companyFilter = Arrays.asList(COMPANY_ID, EQUALS, companyId);
        domain.add(productFilter);
        domain.add(companyFilter);

        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, "product_id", PRODUCT_TMPL_ID, "product_qty", "bom_line_ids", COMPANY_ID));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, "mrp.bom");

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        // Handle Odoo's array format for relational fields
        Map<String, Object> bomData = (Map<String, Object>) result.getFirst();
        Map<String, Object> processedBomData = new HashMap<>(bomData);
        
        // Extract IDs from array format [id, "name"] for relational fields
        extractIdFromOdooArray(processedBomData, bomData, PRODUCT_TMPL_ID);
        extractIdFromOdooArray(processedBomData, bomData, "product_id");
        extractIdFromOdooArray(processedBomData, bomData, COMPANY_ID);

        return objectMapper.convertValue(processedBomData, Bom.class);
    }

    /**
     * Helper method to extract ID from Odoo's array format [id, "name"] for relational fields.
     * 
     * @param processedData The processed data map to update
     * @param originalData The original data from Odoo
     * @param fieldName The field name to process
     */
    private void extractIdFromOdooArray(Map<String, Object> processedData, Map<String, Object> originalData, String fieldName) {
        Object fieldValue = originalData.get(fieldName);
        if (fieldValue instanceof Object[]) {
            Object[] fieldArray = (Object[]) fieldValue;
            if (fieldArray.length > 0) {
                processedData.put(fieldName, fieldArray[0]);
            }
        } else if (fieldValue instanceof List) {
            List<?> fieldList = (List<?>) fieldValue;
            if (!fieldList.isEmpty()) {
                processedData.put(fieldName, fieldList.get(0));
            }
        }
    }

    public void updateBomLines(Integer bomId, List<List<Object>> newBomLineCommands) throws XmlRpcException {
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("bom_line_ids", newBomLineCommands);
        
        execute("mrp.bom", WRITE, Arrays.asList(Collections.singletonList(bomId), updateData));
    }

    public Integer createCategory(Category category) throws Exception {
        Map<String, Object> categoryData = PojoConverter.convertToMap(category);
        return (Integer) execute(PRODUCT_CATEGORY, CREATE, Collections.singletonList(categoryData));
    }


    public ProductAttributeValue searchProductAttributeValueByNameAndAttributeId(String name, Integer attributeId) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val nameFilter = Arrays.asList(NAME, EQUALS, name);
        val attributeFilter = Arrays.asList(ATTRIBUTE_ID, EQUALS, attributeId);
        domain.add(nameFilter);
        domain.add(attributeFilter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, PRODUCT_ATTRIBUTE_VALUE);

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), ProductAttributeValue.class);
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

        val result = performSearch(domain, context, PRODUCT_ATTRIBUTE);

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), ProductAttribute.class);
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

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), Category.class);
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
        return (Integer) execute(PRODUCT_ATTRIBUTE_VALUE, CREATE, Collections.singletonList(attributeValueData));
    }

    public ProductProduct searchProductByDefaultCodeAndCompanyId(String filterValue, Integer companyId) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val filter = Arrays.asList(DEFAULT_CODE, EQUALS, filterValue);
        val companyFilter = Arrays.asList(COMPANY_ID, EQUALS, companyId);
        domain.add(filter);
        domain.add(companyFilter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, PRODUCT_PRODUCT);

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), ProductProduct.class);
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

        val result = performSearch(domain, context, RES_PARTNER);

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), ResPartner.class);
    }

    public Integer createResPartner(ResPartner partner) throws IllegalAccessException, XmlRpcException {
        Map<String, Object> partnerData = PojoConverter.convertToMap(partner);
        return (Integer) execute(RES_PARTNER, CREATE, Collections.singletonList(partnerData));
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

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), UnitOfMeasure.class);
    }

    public Integer createProductTemplate(ProductTemplate product) throws IllegalAccessException, XmlRpcException {
        Map<String, Object> productData = PojoConverter.convertToMap(product);
        return (Integer) execute(PRODUCT_TEMPLATE, CREATE, Collections.singletonList(productData));
    }

    public void mergeProductTemplateAttributes(Integer templateId, Integer sizeAttributeId, Set<Integer> newSizeIds,
                                             Integer colorAttributeId, Set<Integer> newColorIds) throws XmlRpcException {
        val domain = List.of(Arrays.asList(PRODUCT_TMPL_ID, EQUALS, templateId));
        val context = Map.of(FIELDS, Arrays.asList(ID, ATTRIBUTE_ID, VALUE_IDS));
        
        val existingAttributeLines = performSearch(new ArrayList<>(domain),  (Map<String, Object>)(Map)context, PRODUCT_TEMPLATE_ATTRIBUTE_LINE);

        Set<Integer> existingSizeIds = new HashSet<>();
        Set<Integer> existingColorIds = new HashSet<>();
        List<Integer> sizeAttributeLineId = new ArrayList<>();
        List<Integer> colorAttributeLineId = new ArrayList<>();
        
        for (Object lineObj : existingAttributeLines) {
            Map<String, Object> line = (Map<String, Object>) lineObj;

            Object attributeIdObj = line.get(ATTRIBUTE_ID);
            Integer attributeId;
            if (attributeIdObj instanceof Object[]) {
                Object[] attributeIdArray = (Object[]) attributeIdObj;
                attributeId = attributeIdArray.length > 0 ? (Integer) attributeIdArray[0] : null;
            } else if (attributeIdObj instanceof List) {
                List<?> attributeIdList = (List<?>) attributeIdObj;
                attributeId = attributeIdList.isEmpty() ? null : (Integer) attributeIdList.getFirst();
            } else {
                attributeId = (Integer) attributeIdObj;
            }
            
            if (attributeId == null) continue;

            Object valueIdsObj = line.get(VALUE_IDS);
            List<Integer> valueIds;
            if (valueIdsObj instanceof Object[]) {
                Object[] valueIdsArray = (Object[]) valueIdsObj;
                valueIds = Arrays.stream(valueIdsArray)
                        .filter(obj -> obj instanceof Integer)
                        .map(obj -> (Integer) obj)
                        .collect(Collectors.toList());
            } else if (valueIdsObj instanceof List) {
                valueIds = (List<Integer>) valueIdsObj;
            } else {
                valueIds = new ArrayList<>();
            }
            
            if (attributeId.equals(sizeAttributeId)) {
                existingSizeIds.addAll(valueIds);
                sizeAttributeLineId.add((Integer) line.get(ID));
            } else if (attributeId.equals(colorAttributeId)) {
                existingColorIds.addAll(valueIds);
                colorAttributeLineId.add((Integer) line.get(ID));
            }
        }

        Set<Integer> mergedSizeIds = new HashSet<>(existingSizeIds);
        mergedSizeIds.addAll(newSizeIds);
        
        Set<Integer> mergedColorIds = new HashSet<>(existingColorIds);
        mergedColorIds.addAll(newColorIds);
        
        List<List<Object>> updateCommands = new ArrayList<>();

        if (!sizeAttributeLineId.isEmpty()) {
            Set<Integer> newSizeIdsToAdd = new HashSet<>(mergedSizeIds);
            newSizeIdsToAdd.removeAll(existingSizeIds);
            
            if (!newSizeIdsToAdd.isEmpty()) {
                // Use LINK command (4) to add new values without removing existing ones
                List<Object> valueIdsCommand = new ArrayList<>();
                valueIdsCommand.add(4); // LINK command
                valueIdsCommand.add(0); // placeholder
                valueIdsCommand.addAll(newSizeIdsToAdd); // add only new IDs
                
                updateCommands.add(Arrays.asList(1, sizeAttributeLineId.getFirst(), Map.of(VALUE_IDS, valueIdsCommand)));
            }
        } else if (!mergedSizeIds.isEmpty()) {
            // For creating new attribute line: [0, 0, {attribute_id: id, value_ids: [6, 0, [id1, id2, ...]]}]
            List<Object> valueIdsCommand = new ArrayList<>();
            valueIdsCommand.add(6); // SET command for new lines is OK
            valueIdsCommand.add(0); // placeholder
            valueIdsCommand.addAll(mergedSizeIds); // add all IDs directly
            
            updateCommands.add(Arrays.asList(0, 0, Map.of(ATTRIBUTE_ID, sizeAttributeId, VALUE_IDS, valueIdsCommand)));
        }

        if (!colorAttributeLineId.isEmpty()) {
            Set<Integer> newColorIdsToAdd = new HashSet<>(mergedColorIds);
            newColorIdsToAdd.removeAll(existingColorIds); // Remove already existing IDs
            
            if (!newColorIdsToAdd.isEmpty()) {
                // Use LINK command (4) to add new values without removing existing ones
                List<Object> valueIdsCommand = new ArrayList<>();
                valueIdsCommand.add(4); // LINK command
                valueIdsCommand.add(0); // placeholder
                valueIdsCommand.addAll(newColorIdsToAdd); // add only new IDs
                
                updateCommands.add(Arrays.asList(1, colorAttributeLineId.getFirst(), Map.of(VALUE_IDS, valueIdsCommand)));
            }
        } else if (!mergedColorIds.isEmpty()) {
            List<Object> valueIdsCommand = new ArrayList<>();
            valueIdsCommand.add(6); // SET command for new lines is OK
            valueIdsCommand.add(0); // placeholder
            valueIdsCommand.addAll(mergedColorIds); // add all IDs directly
            
            updateCommands.add(Arrays.asList(0, 0, Map.of(ATTRIBUTE_ID, colorAttributeId, VALUE_IDS, valueIdsCommand)));
        }
        
        if (!updateCommands.isEmpty()) {
            Map<String, Object> updateData = new ConcurrentHashMap<>();
            updateData.put(ATTRIBUTE_LINE_IDS, updateCommands);
            
            execute(PRODUCT_TEMPLATE, WRITE, Arrays.asList(Collections.singletonList(templateId), updateData));
        }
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

        if (CollectionUtils.isEmpty(results)) {
            return null;
        }

        return objectMapper.convertValue(results.getFirst(), ProductTemplate.class);
    }

    public ProductProduct findProductVariant(Integer templateId, List<Integer> attributeValueIds, Integer companyId) {
        val domain = new ArrayList<List<?>>();
        domain.add(Arrays.asList(PRODUCT_TMPL_ID, EQUALS, templateId));
        domain.add(Arrays.asList(COMPANY_ID, EQUALS, companyId));

        List<Integer> templateAttributeValueIds = new ArrayList<>();
        
        for (Integer attributeValueId : attributeValueIds) {
            val attributeValueDomain = new ArrayList<List<?>>();
            attributeValueDomain.add(Arrays.asList(PRODUCT_TMPL_ID, EQUALS, templateId));
            attributeValueDomain.add(Arrays.asList(PRODUCT_ATTRIBUTE_VALUE_ID, EQUALS, attributeValueId));
            
            Map<String, Object> attributeValueContext = new ConcurrentHashMap<>();
            attributeValueContext.put(FIELDS, List.of(ID));
            
            val attributeValueResults = performSearch(attributeValueDomain, attributeValueContext, "product.template.attribute.value");
            
            if (CollectionUtils.isEmpty(attributeValueResults)) {
                return null;
            }

            Integer templateAttributeValueId = (Integer) ((Map<String, Object>) attributeValueResults.getFirst()).get(ID);
            templateAttributeValueIds.add(templateAttributeValueId);
        }

        // Add a condition for each template attribute value ID to create AND logic
        for (Integer templateAttributeValueId : templateAttributeValueIds) {
            domain.add(Arrays.asList("product_template_attribute_value_ids", IN, Collections.singletonList(templateAttributeValueId)));
        }
        
        Map<String, Object> context = new ConcurrentHashMap<>();
        context.put(FIELDS, Arrays.asList(ID, NAME, DEFAULT_CODE, "product_template_attribute_value_ids", COMPANY_ID));
        
        val results = performSearch(domain, context, PRODUCT_PRODUCT);
        
        if (CollectionUtils.isEmpty(results)) {
            return null;
        }
        
        return objectMapper.convertValue(results.getFirst(), ProductProduct.class);
    }

    public Integer createPurchaseOrder(Map<String, Object> purchaseOrderData) throws Exception {
        return (Integer) execute("purchase.order", CREATE, Collections.singletonList(purchaseOrderData));
    }

    public ResPartner searchCustomerByName(String customerName) {
        // Criteria
        val domain = new ArrayList<List<?>>();
        val nameFilter = Arrays.asList(NAME, ILIKE, customerName);
        domain.add(nameFilter);

        // Projection and limit
        val context = new HashMap<String, Object>();
        context.put(FIELDS, Arrays.asList(ID, NAME));
        context.put(LIMIT, 1);

        val result = performSearch(domain, context, RES_PARTNER);

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), ResPartner.class);
    }

    public Integer createCustomer(ResPartner customer) throws IllegalAccessException, XmlRpcException {
        Map<String, Object> customerData = PojoConverter.convertToMap(customer);
        return (Integer) execute(RES_PARTNER, CREATE, Collections.singletonList(customerData));
    }
}