package com.apparel.cdc.odoo.service;

import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.entities.Segment;
import com.amazonaws.xray.entities.Subsegment;
import com.apparel.cdc.observability.CdcMetricsService;
import com.apparel.cdc.observability.CdcTracingService;
import com.apparel.cdc.odoo.BomLine;
import com.apparel.cdc.odoo.CdcFenix;
import com.apparel.cdc.odoo.ColorVariant;
import com.apparel.cdc.odoo.Customer;
import com.apparel.cdc.odoo.PoHeader;
import com.apparel.cdc.odoo.model.Category;
import com.apparel.cdc.odoo.model.ManufacturingOrder;
import com.apparel.cdc.odoo.model.ProductAttributeValue;
import com.apparel.cdc.odoo.model.ProductTemplate;
import com.apparel.cdc.odoo.model.PurchaseOrder;
import com.apparel.cdc.odoo.model.ResPartner;
import com.apparel.cdc.odoo.model.SalesOrder;
import com.apparel.cdc.odoo.model.SupplierInfo;
import com.apparel.cdc.odoo.model.WorkCenter;
import io.micrometer.core.annotation.Timed;
import lombok.val;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.HashMap;

import static com.apparel.cdc.utils.CdcConstants.SERVICE_BUSINESS;
import static com.apparel.cdc.utils.CdcConstants.SERVICE_ODOO;
import static com.apparel.cdc.utils.LoggingUtils.debug;
import static com.apparel.cdc.utils.LoggingUtils.error;
import static com.apparel.cdc.utils.LoggingUtils.info;
import static com.apparel.cdc.utils.LoggingUtils.warn;

public class OdooFenixService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OdooFenixService.class);

    public static final String SIZE = "size";
    public static final String COLOR = "color";
    public static final String CONSU = "consu";
    //public static final String MANUFACTURE_ROUTE = "Manufacture";
    public static final String MTO_ROUTE = "Replenish on Order (MTO)";
    //public static final String apparel_TO_TRANSIT = "apparel → Transit (to factory)";
    //public static final String TRANSIT_TO_factory = "Transit → factory (receive)";
    public static final String BUY_ROUTE = "Buy";
    //public static final String BUY_apparel = "Buy apparel";


    private final Integer factoryId;
    private final Integer apparelId;
    private final OdooClient odooClient;
    private final CdcTracingService tracingService;
    private final CdcMetricsService metricsService;

    public OdooFenixService(final OdooClient odooClient, final Integer factoryId, final Integer apparelId,
                            final CdcTracingService tracingService, final CdcMetricsService metricsService) {
        this.odooClient = odooClient;
        this.factoryId = factoryId;
        this.apparelId = apparelId;
        this.tracingService = tracingService;
        this.metricsService = metricsService;
    }

    @Timed(value = "odoo.operation.time",
            description = "Time taken for Odoo material search operations",
            extraTags = {"operation", "search_material", "service", "cdc-postgres"})
    public Integer searchMaterialByCode(final String filterValue) {
        val product = odooClient.searchProductByDefaultCodeAndCompanyId(filterValue, this.factoryId);
        return product != null ? product.id() : null;
    }

    @Timed(value = "odoo.operation.time",
            description = "Time taken for Odoo category creation operations",
            extraTags = {"operation", "create_category", "service", "cdc-postgres"})
    public Integer newCategoryThread(final String value) throws Exception {
        // Search for 'Hilos' category to use as parent
        val hilosCategory = odooClient.searchCategoryByNameAndCompanyId("Hilos", this.factoryId);
        if (hilosCategory == null) {
            throw new RuntimeException("'Hilos' category not found in Odoo. Please create the 'Hilos' category first.");
        }
        
        val category = Category.builder()
                .name(value)
                .parent_id(hilosCategory.id())
                .build();

        return odooClient.createCategory(category);
    }

    @Timed(value = "odoo.operation.time",
            description = "Time taken for Odoo category search operations",
            extraTags = {"operation", "search_category", "service", "cdc-postgres"})
    public Integer searchCategoryThread(final String filterValue) {
        val category = odooClient.searchCategoryByNameAndCompanyId(filterValue, this.factoryId);
        return category != null ? category.id() : null;
    }

    public Integer searchSupplier(final String filterValue) {
        val supplier = odooClient.searchSupplierByNameAndCompanyId(filterValue, this.factoryId);
        return supplier != null ? supplier.id() : null;
    }

    public Integer newVendor(final String name) throws Exception {
        val partner = ResPartner.builder()
                .name(name)
                .supplier_rank(1)
                .company_id(this.factoryId)
                .build();

        return odooClient.createResPartner(partner);

    }

    public Integer newMaterialHilo(final String name, final Integer uomId,
                                   final Integer idCategoria, final String defaultCode, final Integer factoryId,
                                   final Integer vendorId, final Integer buyRoute, final Double weight)
            throws JsonRpcException, IllegalAccessException {

        val product = ProductTemplate.builder()
                .name(name)
                .type(CONSU)
                .uom_id(uomId)
                .categ_id(idCategoria)
                .default_code(defaultCode)
                .company_id(factoryId)
                .route_ids(List.of(buyRoute))
                .is_storable(true)
                .weight(weight)
                .build();

        // Create product template and capture the template ID
        Integer productTemplateId = odooClient.createProductTemplate(product);

        val productVariant = odooClient.searchProductByDefaultCodeAndCompanyId(defaultCode, factoryId);

        if (productVariant == null) {
            throw new RuntimeException("Failed to find ProductProduct variant for default_code: " + defaultCode + " after creating ProductTemplate");
        }

        // Create supplier info record using the template ID we just created
        SupplierInfo supplierInfo = SupplierInfo.builder()
                .partner_id(vendorId)  // Use the partner ID from the company
                .company_id(factoryId)
                .product_tmpl_id(productTemplateId)  // Use the template ID from creation, not from variant
                .product_uom_id(uomId)  // Unit of measure (required field)
                .price(1.0)  // Set a valid price (1.0 instead of 0.0)
                .min_qty(1.0)  // Set minimum quantity to 1.0
                .date_start(formatDateForOdoo(LocalDate.now()))  // Start date
                .date_end(formatDateForOdoo(LocalDate.now().plusYears(1)))  // End date (1 year from now)
                .delay(1)  // Set reasonable lead time (1 day instead of 100)
                .currency_id(1)  // Default currency
                .build();

        odooClient.createSupplierInfo(supplierInfo);

        return productVariant.id();
    }

    public Integer searchUnitOfMeasure(String filterValue) {
        val uom = odooClient.searchUomByName(filterValue);
        return uom != null ? uom.id() : null;
    }

    public Integer getProductAttributeIdByName(String filterValue) {
        val variant = odooClient.searchProductAttributeByName(filterValue);
        return variant != null ? variant.id() : null;
    }

    public Integer searchIdValueVariant(String filterValue, String idVariant) {
        val variant = odooClient.searchProductAttributeValueByNameAndAttributeId(filterValue, Integer.valueOf(idVariant));
        return variant != null ? variant.id() : null;
    }

    public Integer newVariantMaterial(String name, Integer attributeId) throws Exception {
        val attributeValue = ProductAttributeValue.builder()
                .name(name)
                .attribute_id(attributeId)
                .build();

        return odooClient.createProductAttributeValue(attributeValue);
    }

    public Integer searchByProductTemplateIdAndSizeAndColor(Integer productTemplateId, Integer idSize, Integer idColor) {
        val product = odooClient.findProductVariant(
                productTemplateId,
                List.of(idSize,
                        idColor),
                null); // Search across all companies (product visible to both companies)

        return product != null ? product.id() : null;
    }

    public Integer newBOM(Integer productId, Integer productTemplateId, List<BomLine> bomLines) throws Exception {
        // Step 1: Create BOM with lines and operations
        val bomLineCommands = createBomLines(bomLines);
        val operationCommands = createRoutingOperations();

        val bom = com.apparel.cdc.odoo.model.Bom.builder()
                .product_id(productId)
                .product_tmpl_id(productTemplateId)
                .product_qty(1.0)
                .bom_line_ids(bomLineCommands)
                .operation_ids(operationCommands)
                .company_id(this.factoryId)
                .build();

        Integer bomId = odooClient.createBom(bom);
        
        // Step 2: Get the created operation IDs and link them to BOM lines
        linkBomLinesToOperations(bomId, bomLines);
        
        return bomId;
    }

    private List<List<Object>> createBomLines(List<BomLine> bomLines) throws Exception {
        List<List<Object>> bomLineCommands = new ArrayList<>();
        for (BomLine bomLine : bomLines) {
            Map<String, Object> bomLineData = new HashMap<>();
            bomLineData.put("product_id", bomLine.getProductId());
            bomLineData.put("product_qty", bomLine.getProductQty() != null ? bomLine.getProductQty().doubleValue() : 0.0);
            // No operation_id yet - will be linked later

            // BOM line command: (0, 0, bomLineData) - create new BOM line
            List<Object> bomLineCommand = Arrays.asList(0, 0, bomLineData);
            bomLineCommands.add(bomLineCommand);
        }
        return bomLineCommands;
    }

    private List<List<Object>> createRoutingOperations() throws Exception {
        // Get or create work center
        Integer workCenterId = findOrCreateSewingWorkCenter();
        
        List<List<Object>> operationCommands = new ArrayList<>();
        
        Map<String, Object> operationData = new HashMap<>();
        operationData.put("name", "SEWING");
        operationData.put("workcenter_id", workCenterId);
        operationData.put("company_id", this.factoryId);
        operationData.put("time_cycle", 1.0);
        
        List<Object> operationCommand = Arrays.asList(0, 0, operationData);
        operationCommands.add(operationCommand);
        
        return operationCommands;
    }

    private void linkBomLinesToOperations(Integer bomId, List<BomLine> bomLines) throws Exception {
        // Get the SEWING operation ID from the BOM
        Integer sewingOperationId = getSewingOperationIdFromBom(bomId);
        if (sewingOperationId == null) {
            throw new RuntimeException("Failed to find SEWING operation in BOM");
        }

        // Get the created BOM to find the BOM line IDs
        val createdBom = odooClient.searchBomById(bomId);
        if (createdBom == null) {
            throw new RuntimeException("Failed to retrieve created BOM");
        }

        // Get the BOM line IDs from the created BOM
        List<Integer> bomLineIds = getBomLineIdsFromBom(createdBom);
        if (bomLineIds.isEmpty()) {
            throw new RuntimeException("No BOM lines found in created BOM");
        }
        
        // Update each BOM line individually to add operation reference
        for (int i = 0; i < bomLineIds.size() && i < bomLines.size(); i++) {
            Integer bomLineId = bomLineIds.get(i);
            BomLine bomLine = bomLines.get(i);
            
            // Update the specific BOM line with operation reference
            updateBomLineWithOperation(bomLineId, sewingOperationId);
        }
    }

    private List<Integer> getBomLineIdsFromBom(com.apparel.cdc.odoo.model.Bom bom) {
        // Extract BOM line IDs from the BOM's bom_line_ids field
        // This assumes bom_line_ids contains a list of IDs
        List<Integer> bomLineIds = new ArrayList<>();
        if (bom.bom_line_ids() != null) {
            // Parse the bom_line_ids to extract the IDs
            // The format is typically a list of [id, ...] or similar
            // This is a simplified implementation - you may need to adjust based on actual data structure
            try {
                if (bom.bom_line_ids() instanceof List) {
                    List<?> bomLineIdsList = (List<?>) bom.bom_line_ids();
                    for (Object item : bomLineIdsList) {
                        if (item instanceof Integer) {
                            bomLineIds.add((Integer) item);
                        } else if (item instanceof List) {
                            List<?> itemList = (List<?>) item;
                            if (!itemList.isEmpty() && itemList.get(0) instanceof Integer) {
                                bomLineIds.add((Integer) itemList.get(0));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to parse BOM line IDs: {}", e.getMessage());
            }
        }
        return bomLineIds;
    }

    private void updateBomLineWithOperation(Integer bomLineId, Integer operationId) throws Exception {
        // Update the specific BOM line with operation reference
        Map<String, Object> updateData = Map.of("operation_id", operationId);
        odooClient.updateBomLine(bomLineId, updateData);
    }

    private Integer getSewingOperationIdFromBom(Integer bomId) throws Exception {
        // Search for the SEWING operation that belongs to this specific BOM
        val operation = odooClient.searchOperationByNameAndBomId("SEWING", bomId);
        return operation != null ? operation.id() : null;
    }

    private List<Object> createOperationData(Integer workCenterId) {
        // Prepare operation data
        Map<String, Object> operationData = new HashMap<>();
        operationData.put("name", "SEWING");
        operationData.put("workcenter_id", workCenterId);
        operationData.put("company_id", this.factoryId);
        operationData.put("time_cycle", 1.0);


        // Use the command protocol to create the operation
        return List.of(0, 0, operationData);
    }

    public Integer createOrUpdateBOM(Integer productId, Integer productTemplateId, List<BomLine> bomLines) throws Exception {
        // Check if BOM already exists for this product variant
        debug(LOGGER, "Searching for existing BOM for productId: {} and companyId: {}", productId, this.factoryId);
        val existingBom = odooClient.searchBomByProductIdAndCompanyId(productId, this.factoryId);

        if (existingBom != null) {
            info(LOGGER, "Found existing BOM with ID: {} for productId: {}, merging new lines", existingBom.id(), productId);
            // BOM exists, merge the new lines with existing ones
            return mergeBomLines(existingBom.id(), bomLines);
        } else {
            // No BOM exists, create a new one
            info(LOGGER, "No existing BOM found for productId: {}, creating new BOM", productId);
            return newBOM(productId, productTemplateId, bomLines);
        }
    }

    private Integer mergeBomLines(Integer existingBomId, List<BomLine> newBomLines) throws Exception {
        // Create commands to add new BOM lines to existing BOM with nested operations
        val newBomLineCommands = createBomLines(newBomLines);

        // Update the existing BOM with new lines
        odooClient.updateBomLines(existingBomId, newBomLineCommands);
        return existingBomId;
    }

    @Timed(value = "odoo.bom.processing.time",
            description = "Time taken to process BOM headers in Odoo",
            extraTags = {"operation", "process_bom_header", "service", "cdc-postgres"})
    public void processBomHeader(CdcFenix root, Segment segment) throws Exception {
        // Add business context at start
        String styleName = root.customer().name + " " + root.style().getName();
        metricsService.recordOdooOperationSuccess("bom_header_start", styleName);

        // Add business context for tracing
        tracingService.addBusinessContext(segment, styleName, Map.of(
                "customer_name", root.customer().name,
                "style_name", root.style().getName(),
                "color_count", root.style().getColors().size(),
                "entity_type", "bom_header"
        ));

        val attributeSizeId = this.getProductAttributeIdByName(SIZE);
        val attributeColorId = this.getProductAttributeIdByName(COLOR);

        if (attributeSizeId == null) {
            throw new RuntimeException("Size attribute not found in Odoo. Please create the 'size' attribute first.");
        }
        if (attributeColorId == null) {
            throw new RuntimeException("Color attribute not found in Odoo. Please create the 'color' attribute first.");
        }

        // Add tracing for attribute resolution
        tracingService.addBusinessContext(segment, styleName, Map.of(
                "size_attribute_id", attributeSizeId,
                "color_attribute_id", attributeColorId
        ));

        Integer productTemplateId = searchProductTemplateByNameAndCompanyId(styleName, this.factoryId);

        // Add tracing for product template search
        tracingService.addBusinessContext(segment, styleName, Map.of(
                "product_template_exists", productTemplateId != null,
                "product_template_id", productTemplateId != null ? productTemplateId : "new"
        ));

        // Get the partner ID from the factory company ID (needed for supplier info creation)
        val factoryCompany = odooClient.searchPartnerByCompanyId(this.factoryId);
        if (factoryCompany == null) {
            error(LOGGER, "No company found for factory company ID: {}", this.factoryId);
            return;
        }

        Integer factoryPartnerId = factoryCompany.partner_id();
        if (factoryPartnerId == null) {
            error(LOGGER, "No partner ID found in factory company: {}", this.factoryId);
            return;
        }

        Set<Integer> allSizeIds = new HashSet<>();
        Set<Integer> allColorIds = new HashSet<>();

        for (ColorVariant colorVariant : root.style().getColors()) {
            // Add tracing for each color variant processing
            tracingService.addBusinessContext(segment, styleName, Map.of(
                    "processing_variant", colorVariant.size + "_" + colorVariant.color,
                    "variant_size", colorVariant.size,
                    "variant_color", colorVariant.color
            ));

            Integer sizeId = this.searchIdValueVariant(colorVariant.size, attributeSizeId.toString());
            Integer colorId = this.searchIdValueVariant(colorVariant.color, attributeColorId.toString());

            if (sizeId == null) {
                try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_size_variant")) {
                    subsegment.putMetadata(SERVICE_ODOO, "operation", "create_size_variant");
                    subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
                    subsegment.putMetadata(SERVICE_BUSINESS, "size", colorVariant.size);
                    sizeId = this.newVariantMaterial(colorVariant.size, attributeSizeId);
                }
            }

            if (colorId == null) {
                try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_color_variant")) {
                    subsegment.putMetadata(SERVICE_ODOO, "operation", "create_color_variant");
                    subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
                    subsegment.putMetadata(SERVICE_BUSINESS, "color", colorVariant.color);
                    colorId = this.newVariantMaterial(colorVariant.color, attributeColorId);
                }
            }

            allSizeIds.add(sizeId);
            allColorIds.add(colorId);
        }

        // Add tracing for attribute lines preparation
        tracingService.addBusinessContext(segment, styleName, Map.of(
                "total_size_variants", allSizeIds.size(),
                "total_color_variants", allColorIds.size()
        ));

        List<List<Object>> attributeLines = new ArrayList<>();

        if (!allSizeIds.isEmpty()) {
            List<Object> sizeAttributeLine = Arrays.asList(
                    0, 0,
                    Map.of(
                            "attribute_id", attributeSizeId,
                            "value_ids", List.of(Arrays.asList(6, 0, new ArrayList<>(allSizeIds)))
                    )
            );
            attributeLines.add(sizeAttributeLine);
        }

        if (!allColorIds.isEmpty()) {
            List<Object> colorAttributeLine = Arrays.asList(
                    0, 0,
                    Map.of(
                            "attribute_id", attributeColorId,
                            "value_ids", List.of(Arrays.asList(6, 0, new ArrayList<>(allColorIds)))
                    )
            );
            attributeLines.add(colorAttributeLine);
        }

        if (productTemplateId == null) {
            // Add tracing for new product template creation
            try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_product_template")) {
                subsegment.putMetadata(SERVICE_ODOO, "operation", "create_product_template");
                subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
                subsegment.putMetadata(SERVICE_BUSINESS, "template_name", styleName);

                // Get route IDs with for multicompany processing
                //Integer manufactureRouteId = odooClient.searchRouteByName(MANUFACTURE_ROUTE);
                Integer mtoRouteId = odooClient.searchRouteByName(MTO_ROUTE);
                //Integer apparelToTransitRouteId = odooClient.searchRouteByName(apparel_TO_TRANSIT);
                //Integer transitTofactoryRouteId = odooClient.searchRouteByName(TRANSIT_TO_factory);
                //Integer buyapparelRouteId = odooClient.searchRouteByName(BUY_apparel);

                // if (manufactureRouteId == null) {
                //     LOGGER.warn("Manufacture route not found in Odoo. Product may not have proper replenishment rules.");
                // }
                if (mtoRouteId == null) {
                    LOGGER.warn("MTO route not found in Odoo. Product may not have proper replenishment rules.");
                }

                // Search for "Producto Terminado" category by name
                Integer productCategoryId = null;
                val productCategory = odooClient.searchCategoryByNameAndCompanyId("Producto Terminado", this.factoryId);
                if (productCategory != null) {
                    productCategoryId = productCategory.id();
                } else {
                    LOGGER.warn("Product category 'Producto Terminado' not found. Product template creation may fail.");
                    // Try to use default category (All / All) which typically has ID 1
                    val defaultCategory = odooClient.searchCategoryByNameAndCompanyId("All", this.factoryId);
                    if (defaultCategory != null) {
                        productCategoryId = defaultCategory.id();
                        LOGGER.info("Using default category 'All' (ID: {}) instead", productCategoryId);
                    } else {
                        // Last resort: use category ID 1 (standard Odoo default)
                        productCategoryId = 1;
                        LOGGER.warn("No category found, using default category ID 1. This may cause errors if the category doesn't exist.");
                    }
                }

                // Create product template without companyId to make it visible to both companies (Odoo recommended approach)
                val finishedProductTemplate = ProductTemplate.builder()
                        .name(styleName)
                        .type(CONSU)
                        .categ_id(productCategoryId) // Categoria: Producto Terminado (searched dynamically)
                        .uom_id(1)  // Unidad de medida: Unidad
                        .is_storable(true)
                        // Remove seller_ids - we'll create supplier info separately
                        // .route_ids(
                        //         apparelToTransitRouteId != null && mtoRouteId != null &&
                        //                 transitTofactoryRouteId != null && manufactureRouteId != null &&
                        //                 buyapparelRouteId != null ?
                        //                 List.of(apparelToTransitRouteId, mtoRouteId, transitTofactoryRouteId, manufactureRouteId, buyapparelRouteId)
                        //                 : null)
                        .route_ids(List.of(mtoRouteId))
                        .attribute_line_ids(attributeLines)
                        .build();

                productTemplateId = odooClient.createProductTemplate(finishedProductTemplate);

                // Create supplier info record for the Factory partner
                SupplierInfo supplierInfo = SupplierInfo.builder()
                        .partner_id(factoryPartnerId)  // Use the partner ID from the company
                        .company_id(this.apparelId)  // Apparel company context
                        .product_tmpl_id(productTemplateId)  // Product template ID
                        .product_uom_id(1)  // Unit of measure: Unidad (same as product template)
                        .price(1.0)  // Set a valid price (1.0 instead of 0.0)
                        .min_qty(1.0)  // Set minimum quantity to 1.0
                        .date_start(formatDateForOdoo(LocalDate.now()))  // Start date
                        .date_end(formatDateForOdoo(LocalDate.now().plusYears(1)))  // End date (1 year from now)
                        .delay(1)  // Set reasonable lead time (1 day instead of 100)
                        .currency_id(1)  // Default currency
                        .build();

                Integer supplierInfoId = odooClient.createSupplierInfo(supplierInfo);

                // Add tracing for successful template creation
                tracingService.addBusinessContext(segment, styleName, Map.of(
                        "new_product_template_id", productTemplateId,
                        "product_visible_to_both_companies", true,
                        "supplier_info_created", true,
                        "supplier_info_id", supplierInfoId,
                        "factory_seller_id", this.factoryId,
                        "mto_route_id", mtoRouteId
                ));
            }
        } else {
            // Add tracing for existing template update
            try (val subsegment = AWSXRay.beginSubsegment("Odoo-update_product_template")) {
                subsegment.putMetadata(SERVICE_ODOO, "operation", "update_product_template");
                subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
                subsegment.putMetadata(SERVICE_BUSINESS, "template_id", productTemplateId);
                odooClient.mergeProductTemplateAttributes(productTemplateId, attributeSizeId, allSizeIds, attributeColorId, allColorIds);
            }
        }

        // After successful template creation/update
        metricsService.recordOdooOperationSuccess("product_template_created", styleName);

        for (ColorVariant colorVariant : root.style().getColors()) {
            // Add tracing for each BOM processing
            tracingService.addBusinessContext(segment, styleName, Map.of(
                    "processing_bom_for", colorVariant.size + "_" + colorVariant.color,
                    "bom_has_lines", colorVariant.bom != null && colorVariant.bom.type != null && colorVariant.bom.type.lines != null
            ));

            Integer sizeId = this.searchIdValueVariant(colorVariant.size, attributeSizeId.toString());
            Integer colorId = this.searchIdValueVariant(colorVariant.color, attributeColorId.toString());

            if (sizeId == null) {
                sizeId = this.newVariantMaterial(colorVariant.size, attributeSizeId);
            }

            if (colorId == null) {
                colorId = this.newVariantMaterial(colorVariant.color, attributeColorId);
            }

            // Find the specific variant for this size/color combination
            Integer finishedProductId = searchByProductTemplateIdAndSizeAndColor(productTemplateId, sizeId, colorId);

            if (finishedProductId == null) {
                throw new RuntimeException("Product variant not found for template: " + productTemplateId +
                        " with size: " + sizeId + " and color: " + colorId +
                        ". This should not happen after creating the template with all attribute_line_ids.");
            }

            // Remove the duplicate supplier info creation for each variant
            // Supplier info is already created at the product template level (lines 375-387)
            // and applies to all variants of that template

            // Add tracing for product variant resolution
            tracingService.addBusinessContext(segment, styleName, Map.of(
                    "product_variant_id", finishedProductId,
                    "variant_size_id", sizeId,
                    "variant_color_id", colorId
            ));

            if (colorVariant.bom == null || colorVariant.bom.type == null || colorVariant.bom.type.lines == null) {
                throw new RuntimeException("Product variant not found for template: " + productTemplateId);
            }

            // Add tracing for BOM lines processing
            tracingService.addBusinessContext(segment, styleName, Map.of(
                    "bom_lines_count", colorVariant.bom.type.lines.size()
            ));

            for (BomLine line : colorVariant.bom.type.lines) {
                // Add tracing for each BOM line processing
                tracingService.addBusinessContext(segment, styleName, Map.of(
                        "processing_bom_line", line.getDefaultCode(),
                        "line_name", line.getName(),
                        "line_vendor", line.getVendor()
                ));

                Integer idMaterialOdoo = this.searchMaterialByCode(line.getDefaultCode());
                if (idMaterialOdoo == null) {
                    // Add tracing for new material creation
                    try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_material")) {
                        subsegment.putMetadata(SERVICE_ODOO, "operation", "create_material");
                        subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
                        subsegment.putMetadata(SERVICE_BUSINESS, "material_code", line.getDefaultCode());
                        subsegment.putMetadata(SERVICE_BUSINESS, "material_name", line.getName());

                        Integer idCategoriaHilo = this.searchCategoryThread(line.getMasterId());
                        if (idCategoriaHilo == null) {
                            idCategoriaHilo = this.newCategoryThread(line.getMasterId());
                        }

                        Integer vendorId = this.searchSupplier(line.getVendor());
                        if (vendorId == null) {
                            vendorId = this.newVendor(line.getVendor());
                        }

                        Integer uomId = this.searchUnitOfMeasure(line.getMeasure());

                        Integer buyRouteId = odooClient.searchRouteByName(BUY_ROUTE);
                        //Integer mtoRouteId = odooClient.searchRouteByName(MTO_ROUTE);

                        idMaterialOdoo = this.newMaterialHilo(
                                line.getName(), uomId, idCategoriaHilo, line.getDefaultCode(), this.factoryId, vendorId, buyRouteId, line.getWeight());
                    }
                }

                line.setProductId(idMaterialOdoo);
            }

            // Add tracing for BOM creation/update
            try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_or_update_bom")) {
                subsegment.putMetadata(SERVICE_ODOO, "operation", "create_or_update_bom");
                subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
                subsegment.putMetadata(SERVICE_BUSINESS, "variant", colorVariant.size + "_" + colorVariant.color);
                subsegment.putMetadata(SERVICE_BUSINESS, "finished_product_id", finishedProductId);

                Integer bomId = this.createOrUpdateBOM(finishedProductId, productTemplateId, colorVariant.bom.type.lines);

                // Add tracing for successful BOM creation/update
                tracingService.addBusinessContext(segment, styleName, Map.of(
                        "bom_processed_for_variant", colorVariant.size + "_" + colorVariant.color,
                        "finished_product_id", finishedProductId,
                        "bom_id", bomId
                ));
            }

        }

        // After successful BOM creation
        metricsService.recordOdooOperationSuccess("bom_created", styleName);

        // End of method
        metricsService.recordOdooOperationSuccess("bom_header_completed", styleName);
    }

    private Integer searchProductTemplateByNameAndCompanyId(String styleName, Integer factoryId) {
        val productTemplate = odooClient.searchProductTemplateByNameAndCompanyId(styleName, factoryId);
        return productTemplate != null ? productTemplate.id() : null;
    }

    @Timed(value = "odoo.operation.time",
            description = "Time taken for Odoo sales order processing operations",
            extraTags = {"operation", "process_sales_orders", "service", "cdc-postgres"})
    public void processSalesOrders(CdcFenix cdcRoot, Subsegment segment) {
        // Add business context at start
        String styleName = cdcRoot.customer().name + " " + cdcRoot.style().getName();
        metricsService.recordOdooOperationSuccess("sales_order_start", styleName);

        // Add business context for tracing
        tracingService.addBusinessContext(segment, styleName, Map.of(
                "customer_name", cdcRoot.customer().name,
                "style_name", cdcRoot.style().getName(),
                "po_count", cdcRoot.style().getCpos() != null ? cdcRoot.style().getCpos().size() : 0,
                "entity_type", "sales_order"
        ));

        // 1. Find or create customer
        Integer customerId = findOrCreateCustomer(cdcRoot.customer(), styleName);
        if (customerId == null) {
            error(LOGGER, "Failed to find or create customer: {}", cdcRoot.customer().name);
            metricsService.recordOdooOperationFailed("customer_not_found", styleName, null);
            return;
        }

        // 2. Find product template (visible to both companies)
        Integer productTemplateId = searchProductTemplateByNameAndCompanyId(styleName, null);
        if (productTemplateId == null) {
            error(LOGGER, "Product template not found for style: {}", styleName);
            tracingService.addBusinessContext(segment, styleName, Map.of(
                    "error", "product_template_not_found",
                    "style_name", styleName
            ));
            metricsService.recordOdooOperationFailed("product_template_not_found", styleName, null);
            return;
        }

        // 3. Process each sales order header (previously purchase order)
        Optional.ofNullable(cdcRoot.style().getCpos())
                .stream()
                .flatMap(List::stream)
                .forEach(poHeader ->
                        processSalesOrderHeader(cdcRoot.customer(), poHeader, customerId, productTemplateId, styleName)
                );

        metricsService.recordOdooOperationSuccess("sales_orders_completed", styleName);
    }

    private void processSalesOrderHeader(Customer customer, PoHeader poHeader
            , Integer customerId, Integer productTemplateId, String styleName) {
        try (val subsegment = AWSXRay.beginSubsegment("Odoo-process_sales_order_header")) {
            subsegment.putMetadata(SERVICE_ODOO, "operation", "process_sales_order_header");
            subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
            subsegment.putMetadata(SERVICE_BUSINESS, "po_external_id", poHeader.cpo);

            // Get attribute IDs using existing methods
            val attributeSizeId = this.getProductAttributeIdByName(SIZE);
            val attributeColorId = this.getProductAttributeIdByName(COLOR);

            if (attributeSizeId == null || attributeColorId == null) {
                error(LOGGER, "Size or color attributes not found for style: {}", styleName);
                return;
            }

            // Create sales order lines
            List<List<Object>> salesOrderLines = new ArrayList<>();

            Optional.ofNullable(poHeader.colors)
                    .stream()
                    .flatMap(List::stream)
                    .map(poLine -> {
                        Integer sizeId = this.searchIdValueVariant(poLine.size, attributeSizeId.toString());
                        if (sizeId == null) {
                            LOGGER.warn("Size variant '{}' not found for style: {}", poLine.size, styleName);
                            tracingService.addBusinessContext(subsegment, styleName, Map.of(
                                    "variant_error", "size_not_found",
                                    "size", poLine.size
                            ));
                            return Optional.<List<Object>>empty();
                        }

                        Integer colorId = this.searchIdValueVariant(poLine.color, attributeColorId.toString());
                        if (colorId == null) {
                            LOGGER.warn("Color variant '{}' not found for style: {}", poLine.color, styleName);
                            tracingService.addBusinessContext(subsegment, styleName, Map.of(
                                    "variant_error", "color_not_found",
                                    "color", poLine.color
                            ));
                            return Optional.<List<Object>>empty();
                        }

                        Integer productVariantId = this.searchByProductTemplateIdAndSizeAndColor(productTemplateId, sizeId, colorId);
                        if (productVariantId == null) {
                            LOGGER.warn("Product variant not found for style: {} with size: {} and color: {}",
                                    styleName, poLine.size, poLine.color);
                            tracingService.addBusinessContext(subsegment, styleName, Map.of(
                                    "variant_error", "product_variant_not_found",
                                    "size", poLine.size,
                                    "color", poLine.color,
                                    "size_id", sizeId,
                                    "color_id", colorId
                            ));
                            return Optional.<List<Object>>empty();
                        }

                        tracingService.addBusinessContext(subsegment, styleName, Map.of(
                                "variant_found", true,
                                "product_variant_id", productVariantId,
                                "size", poLine.size,
                                "color", poLine.color
                        ));

                        List<Object> salesLineData = Arrays.asList(
                                0, 0,
                                Map.of(
                                        "product_id", productVariantId,
                                        "product_uom_qty", poLine.qty != null ? poLine.qty.doubleValue() : 0.0,
                                        "price_unit", 0.0 // Will be set by product price
                                )
                        );
                        return Optional.of(salesLineData);
                    })
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .forEach(salesOrderLines::add);

            if (salesOrderLines.isEmpty()) {
                LOGGER.warn("No valid sales order lines found for SO header: {}", poHeader.cpo);
                return;
            }

            // Create sales order in draft state first to avoid immediate stock procurement
            SalesOrder salesOrder = SalesOrder.builder()
                    .partner_id(customerId)  // Customer is correct for sales order
                    .name(poHeader.cpo)
                    .company_id(this.apparelId)  // Apparel company sells to customer
                    .currency_id(1) // Default currency
                    .order_line(salesOrderLines)
                    .date_order(new Date())
                    .commitment_date(poHeader.exportationDate)
                    .origin("CDC-" + poHeader.cpo)
                    .state("draft")  // Create in draft state first
                    .build();

            // Confirm the sales order after creation
            try {
                Integer salesOrderId = odooClient.createSalesOrder(salesOrder);
                odooClient.confirmSalesOrder(salesOrderId);

                // Wait for intercompany processes to complete
                try {
                    Thread.sleep(3000); // Wait 3 seconds
                    info(LOGGER, "Waited 3 seconds for intercompany processes to complete");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    warn(LOGGER, "Interrupted while waiting for intercompany processes");
                }

                // Search for purchase orders with matching x_cpo and draft status
                List<PurchaseOrder> purchaseOrders = searchPurchaseOrdersByXcpoAndDraft(poHeader.cpo);

                if (!purchaseOrders.isEmpty()) {
                    info(LOGGER, "Found {} purchase order(s) with x_cpo={} and RFQ status", purchaseOrders.size(), poHeader.cpo);

                    for (PurchaseOrder purchaseOrder : purchaseOrders) {
                        try {
                            // Wait for purchase order to be created
                            try {
                                Thread.sleep(5000); // Wait 5 seconds
                                info(LOGGER, "Waited 5 seconds for purchase order to be created");
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                warn(LOGGER, "Interrupted while waiting for purchase order to be created");
                            }

                            confirmPurchaseOrder(purchaseOrder.id());
                            info(LOGGER, "Confirmed purchase order {} with x_cpo={}", purchaseOrder.id(), poHeader.cpo);

                            tracingService.addBusinessContext(subsegment, styleName, Map.of(
                                    "purchase_order_confirmed", true,
                                    "purchase_order_id", purchaseOrder.id(),
                                    "purchase_order_name", purchaseOrder.name(),
                                    "po_external_id", poHeader.cpo
                            ));
                        } catch (JsonRpcException e) {
                            error(LOGGER, "Failed to confirm purchase order {} with x_cpo={}: {}",
                                    purchaseOrder.id(), poHeader.cpo, e.getMessage());

                            tracingService.addBusinessContext(subsegment, styleName, Map.of(
                                    "purchase_order_confirmation_failed", true,
                                    "purchase_order_id", purchaseOrder.id(),
                                    "po_external_id", poHeader.cpo,
                                    "confirmation_error", e.getMessage()
                            ));
                        }
                    }
                } else {
                    info(LOGGER, "No purchase orders found with x_cpo={} and RFQ status", poHeader.cpo);
                }

                tracingService.addBusinessContext(subsegment, styleName, Map.of(
                        "sales_order_created", true,
                        "sales_order_id", salesOrderId,
                        "sales_order_state", "sale",  // Confirmed state
                        "po_external_id", poHeader.cpo,
                        "lines_count", salesOrderLines.size()
                ));

                info(LOGGER, "Created and confirmed sales order {} for customer {} with {} lines",
                        salesOrderId, customer.name, salesOrderLines.size());

            } catch (JsonRpcException confirmException) {
                LOGGER.warn("Failed to confirm sales order for customer {}, keeping in draft state. Error: {}",
                        customer.name, confirmException.getMessage());

                tracingService.addBusinessContext(subsegment, styleName, Map.of(
                        "sales_order_created", true,
                        "sales_order_state", "draft",  // Draft state due to confirmation failure
                        "po_external_id", poHeader.cpo,
                        "lines_count", salesOrderLines.size(),
                        "confirmation_error", confirmException.getMessage()
                ));
            }
        }
    }

    private Integer findOrCreateCustomer(Customer customer, String styleName) {
        try (val subsegment = AWSXRay.beginSubsegment("Odoo-find_or_create_customer")) {
            subsegment.putMetadata(SERVICE_ODOO, "operation", "find_or_create_customer");
            subsegment.putMetadata(SERVICE_ODOO, "record_id", styleName);
            subsegment.putMetadata(SERVICE_BUSINESS, "customer_name", customer.name);

            val existingCustomer = odooClient.searchCustomerByName(customer.name);

            if (existingCustomer != null) {
                tracingService.addBusinessContext(subsegment, styleName, Map.of(
                        "customer_found", true,
                        "customer_id", existingCustomer.id()
                ));
                return existingCustomer.id();
            }

            // Create new customer
            val newCustomer = ResPartner.builder()
                    .name(customer.name)
                    .build();

            Integer customerId = odooClient.createCustomer(newCustomer);

            tracingService.addBusinessContext(subsegment, styleName, Map.of(
                    "customer_created", true,
                    "customer_id", customerId
            ));

            return customerId;
        } catch (JsonRpcException e) {
            error(LOGGER, "Error finding or creating customer: {}", customer.name, e);
            return null;
        }
    }

    private String formatDateForOdoo(LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    /**
     * Search for Manufacturing Orders by xCpo field
     */
    public List<ManufacturingOrder> searchManufacturingOrdersByXcpo(String xCpo) {
        return odooClient.searchManufacturingOrdersByXcpo(xCpo);
    }

    /**
     * Search for Purchase Orders by xCpo field and draft status
     */
    public List<PurchaseOrder> searchPurchaseOrdersByXcpoAndDraft(String xCpo) {
        return odooClient.searchPurchaseOrdersByXcpoAndState(xCpo, "draft");
    }

    /**
     * Confirm a Purchase Order
     */
    public void confirmPurchaseOrder(Integer purchaseOrderId) throws JsonRpcException {
        odooClient.confirmPurchaseOrder(purchaseOrderId);
    }

    /**
     * Update and confirm a Manufacturing Order
     */
    public void updateAndConfirmManufacturingOrder(Integer moId, String xCorte, Double productQty) throws JsonRpcException {
        odooClient.updateAndConfirmManufacturingOrder(moId, xCorte, productQty);
    }

    // Work Center and Operation methods
    public Integer findOrCreateSewingWorkCenter() throws Exception {
        // Use the existing "Linea 1" work center
        val workCenter = odooClient.searchWorkCenterByNameAndCompanyId("Linea 1", this.factoryId);
        if (workCenter != null) {
            return workCenter.id();
        }

        // If "Linea 1" doesn't exist, create it
        val newWorkCenter = WorkCenter.builder()
                .name("Linea 1")
                .company_id(this.factoryId)
                .build();

        return odooClient.createWorkCenter(newWorkCenter);
    }


}