package com.zuntex.cdc.odoo.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.odoo.model.Bom;
import com.zuntex.cdc.odoo.model.Category;
import com.zuntex.cdc.odoo.model.ProductAttribute;
import com.zuntex.cdc.odoo.model.ProductAttributeValue;
import com.zuntex.cdc.odoo.model.ProductProduct;
import com.zuntex.cdc.odoo.model.ProductTemplate;
import com.zuntex.cdc.odoo.model.ResCompany;
import com.zuntex.cdc.odoo.model.ResPartner;
import com.zuntex.cdc.odoo.model.SalesOrder;
import com.zuntex.cdc.odoo.model.SupplierInfo;
import com.zuntex.cdc.odoo.model.UnitOfMeasure;
import com.zuntex.cdc.utils.PojoConverter;
import lombok.val;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.util.MimeTypeUtils.APPLICATION_JSON_VALUE;

public class OdooClient {

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(OdooClient.class);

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
    private HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OdooClient(final String url, final String db,
                      final String token, final String username) {
        this.url = url;
        this.db = db;
        this.token = token;
        this.username = username;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();

        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        connect();
    }

    private void connect() {
        try {
            JsonRpcRequest.Params authParams = JsonRpcRequest.Params.builder()
                    .service("common")
                    .method("authenticate")
                    .args(Arrays.asList(db, username, token, Map.of()))
                    .build();

            JsonRpcRequest request = new JsonRpcRequest("call", authParams, UUID.randomUUID().toString());

            JsonRpcResponse response = sendRequest(request);

            if (response.getError() != null) {
                throw new RuntimeException("Authentication failed: " + response.getError().getMessage());
            }

            this.uid = (Integer) response.getResult();

        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to Odoo", e);
        }
    }

    /**
     * Generic method to search for a single entity by domain criteria
     *
     * @param domain      The search criteria
     * @param fields      The fields to retrieve
     * @param model       The Odoo model name
     * @param targetClass The target class to convert the result to
     * @return The found entity or null if not found
     */
    private <T> T searchSingleEntity(List<? extends List<?>> domain, List<String> fields, String model, Class<T> targetClass) {
        val context = Map.of(FIELDS, fields, LIMIT, 1);
        val result = performSearch(new ArrayList<>(domain), context, model);

        if (CollectionUtils.isEmpty(result)) {
            return null;
        }

        return objectMapper.convertValue(result.getFirst(), targetClass);
    }

    /**
     * Generic method to create an entity from a POJO
     *
     * @param entity The entity to create
     * @param model  The Odoo model name
     * @return The ID of the created entity
     */
    private <T> Integer createEntity(T entity, String model) throws IllegalAccessException, JsonRpcException {
        Map<String, Object> entityData = PojoConverter.convertToMap(entity);
        return (Integer) execute(model, CREATE, Collections.singletonList(entityData));
    }

    public Integer createBom(Bom bom) throws Exception {
        return createEntity(bom, "mrp.bom");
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
        Map<String, Object> processedBomData = new ConcurrentHashMap<>(bomData);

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
     * @param originalData  The original data from Odoo
     * @param fieldName     The field name to process
     */
    private void extractIdFromOdooArray(Map<String, Object> processedData, Map<String, Object> originalData, String fieldName) {
        Object fieldValue = originalData.get(fieldName);
        if (fieldValue instanceof Object[] fieldArray) {
            if (fieldArray.length > 0) {
                processedData.put(fieldName, fieldArray[0]);
            }
        } else if (fieldValue instanceof List<?> fieldList) {
            if (!fieldList.isEmpty()) {
                processedData.put(fieldName, fieldList.getFirst());
            }
        }
    }

    public void updateBomLines(Integer bomId, List<List<Object>> newBomLineCommands) throws JsonRpcException {
        Map<String, Object> updateData = new ConcurrentHashMap<>();
        updateData.put("bom_line_ids", newBomLineCommands);

        execute("mrp.bom", WRITE, Arrays.asList(Collections.singletonList(bomId), updateData));
    }

    public Integer createCategory(Category category) throws Exception {
        return createEntity(category, PRODUCT_CATEGORY);
    }

    public ProductAttributeValue searchProductAttributeValueByNameAndAttributeId(String name, Integer attributeId) {
        val domain = Arrays.asList(
                Arrays.asList(NAME, EQUALS, name),
                Arrays.asList(ATTRIBUTE_ID, EQUALS, attributeId)
        );
        return searchSingleEntity(domain, Arrays.asList(ID, NAME), PRODUCT_ATTRIBUTE_VALUE, ProductAttributeValue.class);
    }

    public ProductAttribute searchProductAttributeByName(String name) {
        val domain = Collections.singletonList(Arrays.asList(NAME, EQUALS, name));
        return searchSingleEntity(domain, Arrays.asList(ID, NAME), PRODUCT_ATTRIBUTE, ProductAttribute.class);
    }

    public Category searchCategoryByNameAndCompanyId(String name, Integer companyId) {
        val domain = List.of(
                Arrays.asList(NAME, ILIKE, name)
                // Remove company_id filter since product.category doesn't have this field
        );
        return searchSingleEntity(domain, Arrays.asList(ID, NAME), PRODUCT_CATEGORY, Category.class);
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
        } catch (JsonRpcException e) {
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

    private Object execute(String model, String method, List<?> args) throws JsonRpcException {
        JsonRpcRequest.Params executeParams = JsonRpcRequest.Params.builder()
                .service("object")
                .method("execute_kw")
                .args(Arrays.asList(db, uid, token, model, method, args))
                .build();

        JsonRpcRequest request = new JsonRpcRequest("call", executeParams, UUID.randomUUID().toString());

        JsonRpcResponse response = sendRequest(request);

        if (response.getError() != null) {
            val errorData = Optional.of(response.getError())
                    .map(JsonRpcResponse.JsonRpcError::getData)
                    .map(Object::toString)
                    .orElse(response.getError().getMessage());
            LOGGER.info(errorData);
            throw new JsonRpcException(response.getError().getCode(),
                    errorData, response.getError().getData());
        }

        return response.getResult();
    }

    private JsonRpcResponse sendRequest(JsonRpcRequest request) throws JsonRpcException {
        try {
            String requestBody = objectMapper.writeValueAsString(request);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url + "/jsonrpc"))
                    .header(CONTENT_TYPE, APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .timeout(Duration.ofSeconds(60))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new JsonRpcException("HTTP error: " + response.statusCode(), null);
            }

            return objectMapper.readValue(response.body(), JsonRpcResponse.class);

        } catch (IOException | InterruptedException e) {
            throw new JsonRpcException("Failed to send JSON-RPC request", e);
        }
    }

    public Integer createProductAttributeValue(ProductAttributeValue attributeValue) throws IllegalAccessException, JsonRpcException {
        return createEntity(attributeValue, PRODUCT_ATTRIBUTE_VALUE);
    }

    public ProductProduct searchProductByDefaultCodeAndCompanyId(String filterValue, Integer companyId) {
        val domain = Arrays.asList(
                Arrays.asList(DEFAULT_CODE, EQUALS, filterValue),
                Arrays.asList(COMPANY_ID, EQUALS, companyId)
        );
        return searchSingleEntity(domain, Arrays.asList(ID, NAME, PRODUCT_TMPL_ID), PRODUCT_PRODUCT, ProductProduct.class);
    }

    public ResPartner searchSupplierByNameAndCompanyId(String filterValue, Integer companyId) {
        val domain = Arrays.asList(
                Arrays.asList(NAME, ILIKE, filterValue),
                Arrays.asList("supplier_rank", ">", 0),
                Arrays.asList(COMPANY_ID, EQUALS, companyId)
        );
        return searchSingleEntity(domain, Arrays.asList(ID, NAME), RES_PARTNER, ResPartner.class);
    }

    public Integer createResPartner(ResPartner partner) throws IllegalAccessException, JsonRpcException {
        return createEntity(partner, RES_PARTNER);
    }

    public UnitOfMeasure searchUomByName(String filterValue) {
        val domain = List.of(
                Arrays.asList(NAME, ILIKE, filterValue)
        );
        return searchSingleEntity(domain, Arrays.asList(ID, NAME), "uom.uom", UnitOfMeasure.class);
    }

    public Integer createProductTemplate(ProductTemplate product) throws IllegalAccessException, JsonRpcException {
        return createEntity(product, PRODUCT_TEMPLATE);
    }

    public void mergeProductTemplateAttributes(Integer templateId, Integer sizeAttributeId, Set<Integer> newSizeIds,
                                               Integer colorAttributeId, Set<Integer> newColorIds) throws JsonRpcException {
        val domain = List.of(Arrays.asList(PRODUCT_TMPL_ID, EQUALS, templateId));
        val context = Map.of(FIELDS, Arrays.asList(ID, ATTRIBUTE_ID, VALUE_IDS));

        val existingAttributeLines = performSearch(new ArrayList<>(domain), (Map<String, Object>) (Map) context, PRODUCT_TEMPLATE_ATTRIBUTE_LINE);

        Set<Integer> existingSizeIds = new HashSet<>();
        Set<Integer> existingColorIds = new HashSet<>();
        List<Integer> sizeAttributeLineId = new ArrayList<>();
        List<Integer> colorAttributeLineId = new ArrayList<>();

        for (Object lineObj : existingAttributeLines) {
            Map<String, Object> line = (Map<String, Object>) lineObj;

            Object attributeIdObj = line.get(ATTRIBUTE_ID);
            Integer attributeId = getAttributeId(attributeIdObj);

            if (attributeId == null) continue;

            Object valueIdsObj = line.get(VALUE_IDS);
            List<Integer> valueIds;
            if (valueIdsObj instanceof Object[] valueIdsArray) {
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

        checkVariantExistence(sizeAttributeId, existingSizeIds, sizeAttributeLineId, mergedSizeIds, updateCommands);

        checkVariantExistence(colorAttributeId, existingColorIds, colorAttributeLineId, mergedColorIds, updateCommands);

        if (!updateCommands.isEmpty()) {
            Map<String, Object> updateData = new ConcurrentHashMap<>();
            updateData.put(ATTRIBUTE_LINE_IDS, updateCommands);

            execute(PRODUCT_TEMPLATE, WRITE, Arrays.asList(Collections.singletonList(templateId), updateData));
        }
    }

    private void checkVariantExistence(Integer attributeId,
                                       Set<Integer> existingIds,
                                       List<Integer> attributeLineId, Set<Integer> mergedIds,
                                       List<List<Object>> updateCommands) {
        if (!attributeLineId.isEmpty()) {
            Set<Integer> newSizeIdsToAdd = new HashSet<>(mergedIds);
            newSizeIdsToAdd.removeAll(existingIds);

            if (!newSizeIdsToAdd.isEmpty()) {
                // Use LINK command (4) to add new values without removing existing ones
                List<Object> valueIdsCommand = new ArrayList<>();
                valueIdsCommand.add(4); // LINK command
                valueIdsCommand.add(0); // placeholder
                valueIdsCommand.addAll(newSizeIdsToAdd); // add only new IDs

                updateCommands.add(Arrays.asList(1, attributeLineId.getFirst(), Map.of(VALUE_IDS, valueIdsCommand)));
            }
        } else if (!mergedIds.isEmpty()) {
            // For creating new attribute line: [0, 0, {attribute_id: id, value_ids: [6, 0, [id1, id2, ...]]}]
            List<Object> valueIdsCommand = new ArrayList<>();
            valueIdsCommand.add(6); // SET command for new lines is OK
            valueIdsCommand.add(0); // placeholder
            valueIdsCommand.addAll(mergedIds); // add all IDs directly

            updateCommands.add(Arrays.asList(0, 0, Map.of(ATTRIBUTE_ID, attributeId, VALUE_IDS, valueIdsCommand)));
        }
    }

    private static Integer getAttributeId(Object attributeIdObj) {
        Integer attributeId;
        if (attributeIdObj instanceof Object[] attributeIdArray) {
            attributeId = attributeIdArray.length > 0 ? (Integer) attributeIdArray[0] : null;
        } else if (attributeIdObj instanceof List<?> attributeIdList) {
            attributeId = attributeIdList.isEmpty() ? null : (Integer) attributeIdList.getFirst();
        } else {
            attributeId = (Integer) attributeIdObj;
        }
        return attributeId;
    }

    public ProductTemplate searchProductTemplateByNameAndCompanyId(String name, Integer companyId) {
        val domain = new ArrayList<List<?>>();
        domain.add(Arrays.asList(NAME, EQUALS, name));

        // Only add company filter if companyId is provided
        if (companyId != null) {
            domain.add(Arrays.asList(COMPANY_ID, EQUALS, companyId));
        }

        return searchSingleEntity(domain, Arrays.asList(ID, NAME), PRODUCT_TEMPLATE, ProductTemplate.class);
    }

    public ProductProduct findProductVariant(Integer templateId, List<Integer> attributeValueIds, Integer companyId) {
        val domain = new ArrayList<List<?>>();
        domain.add(Arrays.asList(PRODUCT_TMPL_ID, EQUALS, templateId));

        // Only add company filter if companyId is provided
        if (companyId != null) {
            domain.add(Arrays.asList(COMPANY_ID, EQUALS, companyId));
        }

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
        List<String> fields = new ArrayList<>(Arrays.asList(ID, NAME, DEFAULT_CODE, "product_template_attribute_value_ids"));
        if (companyId != null) {
            fields.add(COMPANY_ID);
        }
        context.put(FIELDS, fields);

        val results = performSearch(domain, context, PRODUCT_PRODUCT);

        if (CollectionUtils.isEmpty(results)) {
            return null;
        }

        return objectMapper.convertValue(results.getFirst(), ProductProduct.class);
    }

    public Integer createSalesOrder(SalesOrder salesOrder) throws Exception {
        return createEntity(salesOrder, "sale.order");
    }

    public void confirmSalesOrder(Integer salesOrderId) throws Exception {
        execute("sale.order", "action_confirm", List.of(List.of(salesOrderId)));
    }

    public Integer searchRouteByName(String routeName) {
        val domain = Collections.singletonList(Arrays.asList(NAME, EQUALS, routeName));
        val route = searchSingleEntity(domain, List.of(ID), "stock.route", Map.class);
        return route != null ? (Integer) route.get(ID) : null;
    }

    public ResPartner searchCustomerByName(String customerName) {
        val domain = Collections.singletonList(Arrays.asList(NAME, ILIKE, customerName));
        return searchSingleEntity(domain, Arrays.asList(ID, NAME), RES_PARTNER, ResPartner.class);
    }

    public Integer createCustomer(ResPartner customer) throws IllegalAccessException, JsonRpcException {
        return createEntity(customer, RES_PARTNER);
    }

    public Integer createSupplierInfo(SupplierInfo supplierInfo) throws JsonRpcException, IllegalAccessException {
        return createEntity(supplierInfo, "product.supplierinfo");
    }

    public ResCompany searchPartnerByCompanyId(Integer companyId) {
        val domain = List.of(
                Arrays.asList(ID, EQUALS, companyId)
        );

        return searchSingleEntity(domain, Arrays.asList(ID, NAME, "partner_id"), "res.company", ResCompany.class);
    }
}