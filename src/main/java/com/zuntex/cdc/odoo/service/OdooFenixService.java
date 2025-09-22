package com.zuntex.cdc.odoo.service;

import com.amazonaws.xray.AWSXRay;
import com.zuntex.cdc.observability.CdcMetricsService;
import com.zuntex.cdc.observability.CdcTracingService;
import com.zuntex.cdc.odoo.BomLine;
import com.zuntex.cdc.odoo.CdcFenix;
import com.zuntex.cdc.odoo.ColorVariant;
import com.zuntex.cdc.odoo.Customer;
import com.zuntex.cdc.odoo.PoHeader;
import com.zuntex.cdc.odoo.model.Category;
import com.zuntex.cdc.odoo.model.ProductAttributeValue;
import com.zuntex.cdc.odoo.model.ProductTemplate;
import com.zuntex.cdc.odoo.model.ResPartner;
import com.zuntex.cdc.odoo.model.SalesOrder;
import com.zuntex.cdc.odoo.model.SupplierInfo;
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

public class OdooFenixService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OdooFenixService.class);

    public static final String SIZE = "talla";
    public static final String COLOR = "color";
    public static final String CONSU = "consu";
    public static final String MANUFACTURE_ROUTE = "Manufacture";
    public static final String MTO_ROUTE = "Replenish on Order (MTO)";
    public static final String ZUNTEX_TO_TRANSIT = "Zuntex → Transit (to Texfor)";
    public static final String TRANSIT_TO_TEXFOR = "Transit → Texfor (receive)";
    public static final String BUY_TEXFOR = "Buy Texfor";
    public static final String BUY_ZUNTEX = "Buy Zuntex";


    private final Integer factoryId;
    private final Integer apparelId;
    private final OdooClient odooClient;
    private final CdcTracingService tracingService;
    private final CdcMetricsService metricsService;

    public OdooFenixService(OdooClient odooClient, Integer factoryId, Integer apparelId,
                            CdcTracingService tracingService, CdcMetricsService metricsService) {
        this.odooClient = odooClient;
        this.factoryId = factoryId;
        this.apparelId = apparelId;
        this.tracingService = tracingService;
        this.metricsService = metricsService;
    }

    @Timed(value = "odoo.operation.time",
            description = "Time taken for Odoo material search operations",
            extraTags = {"operation", "search_material", "service", "cdc-postgres"})
    public Integer searchMaterialByCode(String filterValue) {
        val product = odooClient.searchProductByDefaultCodeAndCompanyId(filterValue, this.factoryId);
        return product != null ? product.id() : null;
    }

    @Timed(value = "odoo.operation.time",
            description = "Time taken for Odoo category creation operations",
            extraTags = {"operation", "create_category", "service", "cdc-postgres"})
    public Integer newCategoryThread(String value) throws Exception {
        val category = Category.builder()
                .name(value)
                .parent_id(4) // HILOS
                .build();

        return odooClient.createCategory(category);
    }

    @Timed(value = "odoo.operation.time",
            description = "Time taken for Odoo category search operations",
            extraTags = {"operation", "search_category", "service", "cdc-postgres"})
    public Integer searchCategoryThread(String filterValue) {
        val category = odooClient.searchCategoryByNameAndCompanyId(filterValue, this.factoryId);
        return category != null ? category.id() : null;
    }

    public Integer searchSupplier(String filterValue) {
        val supplier = odooClient.searchSupplierByNameAndCompanyId(filterValue, this.factoryId);
        return supplier != null ? supplier.id() : null;
    }

    public Integer newVendor(String name) throws Exception {
        val partner = ResPartner.builder()
                .name(name)
                .supplier_rank(1)
                .company_id(this.factoryId)
                .build();

        return odooClient.createResPartner(partner);

    }

    public Integer newMaterialHilo(String name, Integer uomId, Integer idCategoria,
                                   String defaultCode, Integer factoryId, Integer vendorId, Integer buyRoute) throws JsonRpcException, IllegalAccessException {

        val product = ProductTemplate.builder()
                .name(name)
                .type(CONSU)
                .uom_id(uomId)
                .categ_id(idCategoria)
                .default_code(defaultCode)
                .company_id(factoryId)
                .route_ids(List.of(buyRoute))
                .build();

        odooClient.createProductTemplate(product);

        val productVariant = odooClient.searchProductByDefaultCodeAndCompanyId(defaultCode, factoryId);

        if (productVariant == null) {
            throw new RuntimeException("Failed to find ProductProduct variant for default_code: " + defaultCode + " after creating ProductTemplate");
        }

        // Create supplier info record
        SupplierInfo supplierInfo = SupplierInfo.builder()
                .partner_id(vendorId)  // Use the partner ID from the company
                .company_id(factoryId)
                .product_tmpl_id(productVariant.getProductTemplateId())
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

        val bomLineCommands = createBomHeader(bomLines);

        val bom = com.zuntex.cdc.odoo.model.Bom.builder()
                .product_id(productId)
                .product_tmpl_id(productTemplateId)
                .product_qty(1.0)
                .bom_line_ids(bomLineCommands)
                .company_id(this.factoryId)
                .build();

        return odooClient.createBom(bom);
    }

    private List<List<Object>> createBomHeader(List<BomLine> bomLines) {
        List<List<Object>> bomLineCommands = new ArrayList<>();
        for (BomLine bomLine : bomLines) {
            List<Object> bomLineCommand = Arrays.asList(
                    0, 0,
                    Map.of(
                            "product_id", bomLine.getProduct_id(),
                            "product_qty", bomLine.getProduct_qty() != null ? bomLine.getProduct_qty().doubleValue() : 0.0
                    )
            );
            bomLineCommands.add(bomLineCommand);
        }
        return bomLineCommands;
    }

    public Integer createOrUpdateBOM(Integer productId, Integer productTemplateId, List<BomLine> bomLines) throws Exception {
        // Check if BOM already exists for this product variant
        LOGGER.debug("Searching for existing BOM for product_id: {} and company_id: {}", productId, this.factoryId);
        val existingBom = odooClient.searchBomByProductIdAndCompanyId(productId, this.factoryId);

        if (existingBom != null) {
            LOGGER.info("Found existing BOM with ID: {} for product_id: {}, merging new lines", existingBom.id(), productId);
            // BOM exists, merge the new lines with existing ones
            return mergeBomLines(existingBom.id(), bomLines);
        } else {
            LOGGER.info("No existing BOM found for product_id: {}, creating new BOM", productId);
            // BOM doesn't exist, create a new one
            return newBOM(productId, productTemplateId, bomLines);
        }
    }

    private Integer mergeBomLines(Integer existingBomId, List<BomLine> newBomLines) throws Exception {
        // Create commands to add new BOM lines to existing BOM
        val newBomLineCommands = createBomHeader(newBomLines);

        // Update the existing BOM with new lines
        odooClient.updateBomLines(existingBomId, newBomLineCommands);
        return existingBomId;
    }

    @Timed(value = "odoo.bom.processing.time",
            description = "Time taken to process BOM headers in Odoo",
            extraTags = {"operation", "process_bom_header", "service", "cdc-postgres"})
    public void bomHeader(CdcFenix root) throws Exception {
        // Add business context at start
        String styleName = root.customer().name + " " + root.style().name;
        metricsService.recordOdooOperationSuccess("bom_header_start", styleName);

        // Add business context for tracing
        tracingService.addBusinessContext(styleName, Map.of(
                "customer_name", root.customer().name,
                "style_name", root.style().name,
                "color_count", root.style().colors.size(),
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
        tracingService.addBusinessContext(styleName, Map.of(
                "size_attribute_id", attributeSizeId,
                "color_attribute_id", attributeColorId
        ));

        Integer productTemplateId = searchProductTemplateByNameAndCompanyId(styleName, this.factoryId);

        // Add tracing for product template search
        tracingService.addBusinessContext(styleName, Map.of(
                "product_template_exists", productTemplateId != null,
                "product_template_id", productTemplateId != null ? productTemplateId : "new"
        ));

        // Get the partner ID from the factory company ID (needed for supplier info creation)
        val factoryCompany = odooClient.searchPartnerByCompanyId(this.factoryId);
        if (factoryCompany == null) {
            LOGGER.error("No company found for factory company ID: {}", this.factoryId);
            return;
        }

        Integer factoryPartnerId = factoryCompany.getPartnerId();
        if (factoryPartnerId == null) {
            LOGGER.error("No partner ID found in factory company: {}", this.factoryId);
            return;
        }

        Set<Integer> allSizeIds = new HashSet<>();
        Set<Integer> allColorIds = new HashSet<>();

        for (ColorVariant colorVariant : root.style().colors) {
            // Add tracing for each color variant processing
            tracingService.addBusinessContext(styleName, Map.of(
                    "processing_variant", colorVariant.size + "_" + colorVariant.color,
                    "variant_size", colorVariant.size,
                    "variant_color", colorVariant.color
            ));

            Integer sizeId = this.searchIdValueVariant(colorVariant.size, attributeSizeId.toString());
            Integer colorId = this.searchIdValueVariant(colorVariant.color, attributeColorId.toString());

            if (sizeId == null) {
                try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_size_variant")) {
                    subsegment.putMetadata("odoo", "operation", "create_size_variant");
                    subsegment.putMetadata("odoo", "record_id", styleName);
                    subsegment.putMetadata("business", "size", colorVariant.size);
                    sizeId = this.newVariantMaterial(colorVariant.size, attributeSizeId);
                }
            }

            if (colorId == null) {
                try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_color_variant")) {
                    subsegment.putMetadata("odoo", "operation", "create_color_variant");
                    subsegment.putMetadata("odoo", "record_id", styleName);
                    subsegment.putMetadata("business", "color", colorVariant.color);
                    colorId = this.newVariantMaterial(colorVariant.color, attributeColorId);
                }
            }

            allSizeIds.add(sizeId);
            allColorIds.add(colorId);
        }

        // Add tracing for attribute lines preparation
        tracingService.addBusinessContext(styleName, Map.of(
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
                subsegment.putMetadata("odoo", "operation", "create_product_template");
                subsegment.putMetadata("odoo", "record_id", styleName);
                subsegment.putMetadata("business", "template_name", styleName);

                // Get route IDs with for multicompany processing
                Integer manufactureRouteId = odooClient.searchRouteByName(MANUFACTURE_ROUTE);
                Integer mtoRouteId = odooClient.searchRouteByName(MTO_ROUTE);
                Integer zuntexToTransitRouteId = odooClient.searchRouteByName(ZUNTEX_TO_TRANSIT);
                Integer transitToTexforRouteId = odooClient.searchRouteByName(TRANSIT_TO_TEXFOR);
                Integer buyZuntexRouteId = odooClient.searchRouteByName(BUY_ZUNTEX);

                if (manufactureRouteId == null) {
                    LOGGER.warn("Manufacture route not found in Odoo. Product may not have proper replenishment rules.");
                }
                if (mtoRouteId == null) {
                    LOGGER.warn("MTO route not found in Odoo. Product may not have proper replenishment rules.");
                }

                // Create product template without company_id to make it visible to both companies (Odoo recommended approach)
                val finishedProductTemplate = ProductTemplate.builder()
                        .name(styleName)
                        .type(CONSU)
                        .categ_id(5) // Categoria: Producto Terminado
                        .uom_id(1)  // Unidad de medida: Unidad
                        // Remove seller_ids - we'll create supplier info separately
                        .route_ids(
                                zuntexToTransitRouteId != null && mtoRouteId != null &&
                                transitToTexforRouteId != null && manufactureRouteId != null &&
                                buyZuntexRouteId != null ?
                                    List.of(zuntexToTransitRouteId, mtoRouteId, transitToTexforRouteId, manufactureRouteId, buyZuntexRouteId)
                                : null)
                        .attribute_line_ids(attributeLines)
                        .build();

                productTemplateId = odooClient.createProductTemplate(finishedProductTemplate);

                // Create supplier info record for the Factory partner
                SupplierInfo supplierInfo = SupplierInfo.builder()
                        .partner_id(factoryPartnerId)  // Use the partner ID from the company
                        .company_id(this.apparelId)  // Apparel company context
                        .product_tmpl_id(productTemplateId)  // Product template ID
                        .price(1.0)  // Set a valid price (1.0 instead of 0.0)
                        .min_qty(1.0)  // Set minimum quantity to 1.0
                        .date_start(formatDateForOdoo(LocalDate.now()))  // Start date
                        .date_end(formatDateForOdoo(LocalDate.now().plusYears(1)))  // End date (1 year from now)
                        .delay(1)  // Set reasonable lead time (1 day instead of 100)
                        .currency_id(1)  // Default currency
                        .build();

                Integer supplierInfoId = odooClient.createSupplierInfo(supplierInfo);

                // Add tracing for successful template creation
                tracingService.addBusinessContext(styleName, Map.of(
                        "new_product_template_id", productTemplateId,
                        "product_visible_to_both_companies", true,
                        "supplier_info_created", true,
                        "supplier_info_id", supplierInfoId,
                        "factory_seller_id", this.factoryId,
                        "manufacture_route_id", MANUFACTURE_ROUTE
                ));
            }
        } else {
            // Add tracing for existing template update
            try (val subsegment = AWSXRay.beginSubsegment("Odoo-update_product_template")) {
                subsegment.putMetadata("odoo", "operation", "update_product_template");
                subsegment.putMetadata("odoo", "record_id", styleName);
                subsegment.putMetadata("business", "template_id", productTemplateId);
                odooClient.mergeProductTemplateAttributes(productTemplateId, attributeSizeId, allSizeIds, attributeColorId, allColorIds);
            }
        }

        // After successful template creation/update
        metricsService.recordOdooOperationSuccess("product_template_created", styleName);

        for (ColorVariant colorVariant : root.style().colors) {
            // Add tracing for each BOM processing
            tracingService.addBusinessContext(styleName, Map.of(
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
            tracingService.addBusinessContext(styleName, Map.of(
                    "product_variant_id", finishedProductId,
                    "variant_size_id", sizeId,
                    "variant_color_id", colorId
            ));

            if (colorVariant.bom != null && colorVariant.bom.type != null) {

                if (colorVariant.bom.type.lines != null) {
                    // Add tracing for BOM lines processing
                    tracingService.addBusinessContext(styleName, Map.of(
                            "bom_lines_count", colorVariant.bom.type.lines.size()
                    ));

                    for (BomLine line : colorVariant.bom.type.lines) {
                        // Add tracing for each BOM line processing
                        tracingService.addBusinessContext(styleName, Map.of(
                                "processing_bom_line", line.default_code,
                                "line_name", line.name,
                                "line_vendor", line.vendor
                        ));

                        Integer idMaterialOdoo = this.searchMaterialByCode(line.default_code);
                        if (idMaterialOdoo == null) {
                            // Add tracing for new material creation
                            try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_material")) {
                                subsegment.putMetadata("odoo", "operation", "create_material");
                                subsegment.putMetadata("odoo", "record_id", styleName);
                                subsegment.putMetadata("business", "material_code", line.default_code);
                                subsegment.putMetadata("business", "material_name", line.name);

                                Integer idCategoriaHilo = this.searchCategoryThread(line.master_id);
                                if (idCategoriaHilo == null) {
                                    idCategoriaHilo = this.newCategoryThread(line.master_id);
                                }

                                Integer vendorId = this.searchSupplier(line.vendor);
                                if (vendorId == null) {
                                    vendorId = this.newVendor(line.vendor);
                                }

                                Integer uomId = this.searchUnitOfMeasure(line.measure);

                                Integer buyTexforRouteId = odooClient.searchRouteByName(BUY_TEXFOR);

                                idMaterialOdoo = this.newMaterialHilo(
                                        line.name, uomId, idCategoriaHilo, line.default_code, this.factoryId, vendorId, buyTexforRouteId);
                            }
                        }

                        line.setProduct_id(idMaterialOdoo);
                    }

                    // Add tracing for BOM creation/update
                    try (val subsegment = AWSXRay.beginSubsegment("Odoo-create_or_update_bom")) {
                        subsegment.putMetadata("odoo", "operation", "create_or_update_bom");
                        subsegment.putMetadata("odoo", "record_id", styleName);
                        subsegment.putMetadata("business", "variant", colorVariant.size + "_" + colorVariant.color);
                        subsegment.putMetadata("business", "finished_product_id", finishedProductId);

                        Integer bomId = this.createOrUpdateBOM(finishedProductId, productTemplateId, colorVariant.bom.type.lines);

                        // Add tracing for successful BOM creation/update
                        tracingService.addBusinessContext(styleName, Map.of(
                                "bom_processed_for_variant", colorVariant.size + "_" + colorVariant.color,
                                "finished_product_id", finishedProductId,
                                "bom_id", bomId
                        ));
                    }
                }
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
    public void processSalesOrders(CdcFenix cdcRoot) {
        // Add business context at start
        String styleName = cdcRoot.customer().name + " " + cdcRoot.style().name;
        metricsService.recordOdooOperationSuccess("sales_order_start", styleName);

        // Add business context for tracing
        tracingService.addBusinessContext(styleName, Map.of(
                "customer_name", cdcRoot.customer().name,
                "style_name", cdcRoot.style().name,
                "po_count", cdcRoot.style().cpos != null ? cdcRoot.style().cpos.size() : 0,
                "entity_type", "sales_order"
        ));

        // 1. Find or create customer
        Integer customerId = findOrCreateCustomer(cdcRoot.customer(), styleName);
        if (customerId == null) {
            LOGGER.error("Failed to find or create customer: {}", cdcRoot.customer().name);
            metricsService.recordOdooOperationFailed("customer_not_found", styleName, null);
            return;
        }

        // 2. Find product template (visible to both companies)
        Integer productTemplateId = searchProductTemplateByNameAndCompanyId(styleName, null);
        if (productTemplateId == null) {
            LOGGER.error("Product template not found for style: {}", styleName);
            tracingService.addBusinessContext(styleName, Map.of(
                    "error", "product_template_not_found",
                    "style_name", styleName
            ));
            metricsService.recordOdooOperationFailed("product_template_not_found", styleName, null);
            return;
        }

        // 3. Process each sales order header (previously purchase order)
        Optional.ofNullable(cdcRoot.style().cpos)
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
            subsegment.putMetadata("odoo", "operation", "process_sales_order_header");
            subsegment.putMetadata("odoo", "record_id", styleName);
            subsegment.putMetadata("business", "po_external_id", poHeader.cpo);

            // Get attribute IDs using existing methods
            val attributeSizeId = this.getProductAttributeIdByName(SIZE);
            val attributeColorId = this.getProductAttributeIdByName(COLOR);

            if (attributeSizeId == null || attributeColorId == null) {
                LOGGER.error("Size or color attributes not found for style: {}", styleName);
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
                            tracingService.addBusinessContext(styleName, Map.of(
                                    "variant_error", "size_not_found",
                                    "size", poLine.size
                            ));
                            return Optional.<List<Object>>empty();
                        }

                        Integer colorId = this.searchIdValueVariant(poLine.color, attributeColorId.toString());
                        if (colorId == null) {
                            LOGGER.warn("Color variant '{}' not found for style: {}", poLine.color, styleName);
                            tracingService.addBusinessContext(styleName, Map.of(
                                    "variant_error", "color_not_found",
                                    "color", poLine.color
                            ));
                            return Optional.<List<Object>>empty();
                        }

                        Integer productVariantId = this.searchByProductTemplateIdAndSizeAndColor(productTemplateId, sizeId, colorId);
                        if (productVariantId == null) {
                            LOGGER.warn("Product variant not found for style: {} with size: {} and color: {}",
                                    styleName, poLine.size, poLine.color);
                            tracingService.addBusinessContext(styleName, Map.of(
                                    "variant_error", "product_variant_not_found",
                                    "size", poLine.size,
                                    "color", poLine.color,
                                    "size_id", sizeId,
                                    "color_id", colorId
                            ));
                            return Optional.<List<Object>>empty();
                        }

                        tracingService.addBusinessContext(styleName, Map.of(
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

            Integer salesOrderId = odooClient.createSalesOrder(salesOrder);

            // Confirm the sales order after creation
            try {
                odooClient.confirmSalesOrder(salesOrderId);
                
                tracingService.addBusinessContext(styleName, Map.of(
                        "sales_order_created", true,
                        "sales_order_id", salesOrderId,
                        "sales_order_state", "sale",  // Confirmed state
                        "po_external_id", poHeader.cpo,
                        "lines_count", salesOrderLines.size()
                ));

                LOGGER.info("Created and confirmed sales order {} for customer {} with {} lines",
                        salesOrderId, customer.name, salesOrderLines.size());
                        
            } catch (Exception confirmException) {
                LOGGER.warn("Failed to confirm sales order {} for customer {}, keeping in draft state. Error: {}", 
                        salesOrderId, customer.name, confirmException.getMessage());
                
                tracingService.addBusinessContext(styleName, Map.of(
                        "sales_order_created", true,
                        "sales_order_id", salesOrderId,
                        "sales_order_state", "draft",  // Draft state due to confirmation failure
                        "po_external_id", poHeader.cpo,
                        "lines_count", salesOrderLines.size(),
                        "confirmation_error", confirmException.getMessage()
                ));
            }

        } catch (Exception e) {
            LOGGER.error("Error processing sales order header: {}", poHeader.cpo, e);
            tracingService.addBusinessContext(styleName, Map.of(
                    "sales_order_header_error", e.getMessage(),
                    "po_external_id", poHeader.cpo
            ));
            metricsService.recordOdooOperationFailed("sales_order_header_processing_failed", styleName, null);
        }
    }

    private Integer findOrCreateCustomer(Customer customer, String styleName) {
        try (val subsegment = AWSXRay.beginSubsegment("Odoo-find_or_create_customer")) {
            subsegment.putMetadata("odoo", "operation", "find_or_create_customer");
            subsegment.putMetadata("odoo", "record_id", styleName);
            subsegment.putMetadata("business", "customer_name", customer.name);

            val existingCustomer = odooClient.searchCustomerByName(customer.name);

            if (existingCustomer != null) {
                tracingService.addBusinessContext(styleName, Map.of(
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

            tracingService.addBusinessContext(styleName, Map.of(
                    "customer_created", true,
                    "customer_id", customerId
            ));

            return customerId;
        } catch (Exception e) {
            LOGGER.error("Error finding or creating customer: {}", customer.name, e);
            tracingService.addBusinessContext(styleName, Map.of(
                    "customer_error", e.getMessage()
            ));
            return null;
        }
    }

    private String formatDateForOdoo(LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
}