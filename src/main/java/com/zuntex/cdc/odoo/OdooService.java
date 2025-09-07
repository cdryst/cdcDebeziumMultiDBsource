package com.zuntex.cdc.odoo;

import com.amazonaws.xray.AWSXRay;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.odoo.model.Category;
import com.zuntex.cdc.odoo.model.ProductAttributeValue;
import com.zuntex.cdc.odoo.model.ProductTemplate;
import com.zuntex.cdc.odoo.model.ResPartner;
import com.zuntex.cdc.observability.CdcTracingService;
import com.zuntex.cdc.observability.CdcMetricsService;
import lombok.val;
import org.apache.xmlrpc.XmlRpcException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.micrometer.core.annotation.Timed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class OdooService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OdooService.class);

    public static final String SIZE = "talla";
    public static final String COLOR = "color";
    public static final String CONSU = "consu";
    private final Integer factoryId;
    private final String apparelId;
    private final OdooClient odooClient;
    private final ObjectMapper objectMapper;
    private final CdcTracingService tracingService;
    private final CdcMetricsService metricsService;

    public OdooService(OdooClient odooClient, Integer factoryId, String apparelId, 
                      CdcTracingService tracingService, CdcMetricsService metricsService) {
        this.odooClient = odooClient;
        this.factoryId = factoryId;
        this.apparelId = apparelId;
        this.tracingService = tracingService;
        this.metricsService = metricsService;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Timed(value = "odoo.operation.time",
           description = "Time taken for Odoo material search operations",
           extraTags = {"operation", "search_material", "service", "cdc-postgres"})
    public Integer searchMaterialByCode(String filterValue) {
        val product = odooClient.searchProductByDefaultCodeAndCompanyId(filterValue, this.factoryId);
        return product != null ? product.getId() : null;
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
        return category != null ? category.getId() : null;
    }

    public Integer searchSupplier(String filterValue) {
        val supplier = odooClient.searchSupplierByNameAndCompanyId(filterValue, this.factoryId);
        return supplier != null ? supplier.getId() : null;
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
                                   String defaultCode, Integer factoryId, Integer vendorId) throws XmlRpcException, IllegalAccessException {

        val product = ProductTemplate.builder()
                .name(name)
                .type(CONSU)
                .uom_id(uomId)
                .categ_id(idCategoria)
                .default_code(defaultCode)
                .company_id(factoryId)
                .seller_ids(List.of(
                        List.of(0, 0, Map.of("partner_id", vendorId))
                ))
                .build();

        odooClient.createProductTemplate(product);

        // After creating the template, we need to find the ProductProduct variant
        // For materials without variants, there should be only one variant
        val productVariant = odooClient.searchProductByDefaultCodeAndCompanyId(defaultCode, factoryId);

        if (productVariant == null) {
            throw new RuntimeException("Failed to find ProductProduct variant for default_code: " + defaultCode + " after creating ProductTemplate");
        }

        return productVariant.getId();
    }

    public Integer searchUnitOfMeasure(String filterValue) {
        val uom = odooClient.searchUomByNameAndCompanyId(filterValue
                , this.factoryId);
        return uom != null ? uom.getId() : null;
    }

    public Integer getProductAttributeIdByName(String filterValue) {
        val variant = odooClient.searchProductAttributeByName(filterValue);
        return variant != null ? variant.getId() : null;
    }

    public Integer searchIdValueVariant(String filterValue, String idVariant) {
        val variant = odooClient.searchProductAttributeValueByNameAndAttributeId(filterValue, Integer.valueOf(idVariant));
        return variant != null ? variant.getId() : null;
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
                this.factoryId);

        return product != null ? product.getId() : null;
    }

    public Integer newBOM(Integer productId, Integer productTemplateId, List<BomLine> bomLines) throws Exception {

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

        val bom = com.zuntex.cdc.odoo.model.Bom.builder()
                .product_id(productId)
                .product_tmpl_id(productTemplateId)
                .product_qty(1.0)
                .bom_line_ids(bomLineCommands)
                .company_id(this.factoryId)
                .build();

        return odooClient.createBom(bom);
    }

    public Integer createOrUpdateBOM(Integer productId, Integer productTemplateId, List<BomLine> bomLines) throws Exception {
        // Check if BOM already exists for this product variant
        LOGGER.debug("Searching for existing BOM for product_id: {} and company_id: {}", productId, this.factoryId);
        val existingBom = odooClient.searchBomByProductIdAndCompanyId(productId, this.factoryId);
        
        if (existingBom != null) {
            LOGGER.info("Found existing BOM with ID: {} for product_id: {}, merging new lines", existingBom.getId(), productId);
            // BOM exists, merge the new lines with existing ones
            return mergeBomLines(existingBom.getId(), bomLines);
        } else {
            LOGGER.info("No existing BOM found for product_id: {}, creating new BOM", productId);
            // BOM doesn't exist, create a new one
            return newBOM(productId, productTemplateId, bomLines);
        }
    }

    private Integer mergeBomLines(Integer existingBomId, List<BomLine> newBomLines) throws Exception {
        // Create commands to add new BOM lines to existing BOM
        List<List<Object>> newBomLineCommands = new ArrayList<>();
        for (BomLine bomLine : newBomLines) {
            List<Object> bomLineCommand = Arrays.asList(
                    0, 0, // Create new line
                    Map.of(
                            "product_id", bomLine.getProduct_id(),
                            "product_qty", bomLine.getProduct_qty() != null ? bomLine.getProduct_qty().doubleValue() : 0.0
                    )
            );
            newBomLineCommands.add(bomLineCommand);
        }

        // Update the existing BOM with new lines
        odooClient.updateBomLines(existingBomId, newBomLineCommands);
        return existingBomId;
    }

    @Timed(value = "odoo.bom.processing.time",
           description = "Time taken to process BOM headers in Odoo",
           extraTags = {"operation", "process_bom_header", "service", "cdc-postgres"})
    public void bomHeader(CdcBom root) throws Exception {
        // Add business context at start
        String styleName = root.customer.name + " " + root.style.name;
        metricsService.recordOdooOperationSuccess("bom_header_start", styleName);
        
        // Add business context for tracing
        tracingService.addBusinessContext(styleName, Map.of(
            "customer_name", root.customer.name,
            "style_name", root.style.name,
            "color_count", root.style.colors.size(),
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

        Set<Integer> allSizeIds = new HashSet<>();
        Set<Integer> allColorIds = new HashSet<>();

        for (ColorVariant colorVariant : root.style.colors) {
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
                
                val finishedProductTemplate = ProductTemplate.builder()
                        .name(styleName)
                        .type(CONSU)
                        .categ_id(5) // Categoria: Producto Terminado
                        .uom_id(1)  // Unidad de medida: Unidad
                        .company_id(this.factoryId)
                        .attribute_line_ids(attributeLines)
                        .build();

                productTemplateId = odooClient.createProductTemplate(finishedProductTemplate);
                
                // Add tracing for successful template creation
                tracingService.addBusinessContext(styleName, Map.of(
                    "new_product_template_id", productTemplateId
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

        for (ColorVariant colorVariant : root.style.colors) {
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

                                idMaterialOdoo = this.newMaterialHilo(
                                        line.name, uomId, idCategoriaHilo, line.default_code, this.factoryId, vendorId);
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
        return productTemplate != null ? productTemplate.getId() : null;
    }
}
