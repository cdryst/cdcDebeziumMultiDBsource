package com.zuntex.cdc.odoo;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.odoo.model.Category;
import com.zuntex.cdc.odoo.model.ProductAttributeValue;
import com.zuntex.cdc.odoo.model.ProductProduct;
import com.zuntex.cdc.odoo.model.ProductTemplate;
import com.zuntex.cdc.odoo.model.ResPartner;
import lombok.val;
import org.apache.xmlrpc.XmlRpcException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OdooService {

    public static final String SIZE = "size";
    public static final String COLOR = "color";
    public static final String CONSU = "consu";
    private final Integer factoryId;
    private final String apparelId;
    private final OdooClient odooClient;
    private final ObjectMapper objectMapper;

    public OdooService(OdooClient odooClient, Integer factoryId, String apparelId) {
        this.odooClient = odooClient;
        this.factoryId = factoryId;
        this.apparelId = apparelId;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public Integer searchMaterialByCode(String filterValue) {

        val product = odooClient.searchProductByDefaultCodeAndCompanyId(filterValue, this.factoryId);
        return product != null ? product.getId() : null;

    }

    public Integer newCategoryThread(String value) throws Exception {
        val category = Category.builder()
                .name(value)
                .parent_id(4) // HILOS
                .build();

        return odooClient.createCategory(category);

    }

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

    public Integer searchVariantMaterialId(String filterValue) {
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

    public Integer createFinishedProduct(String name,
                                         Integer idAttSize, Integer size,
                                         Integer idAttColor, Integer color) throws Exception {
        List<List<Object>> attributeLines = new ArrayList<>();

        if (idAttSize != null && size != null) {
            List<Object> sizeAttributeLine = Arrays.asList(
                    0, 0,
                    Map.of(
                            "attribute_id", idAttSize,
                            "value_ids", List.of(Arrays.asList(6, 0, List.of(size)))
                    )
            );
            attributeLines.add(sizeAttributeLine);
        }

        if (idAttColor != null && color != null) {
            List<Object> colorAttributeLine = Arrays.asList(
                    0, 0,
                    Map.of(
                            "attribute_id", idAttColor,
                            "value_ids", List.of(Arrays.asList(6, 0, List.of(color)))
                    )
            );
            attributeLines.add(colorAttributeLine);
        }

        val productTemplate = ProductTemplate.builder()
                .name(name)
                .type(CONSU)
                .categ_id(5) // Categoria: Producto Terminado
                .uom_id(1)  // Unidad de medida: Unidad
                .company_id(this.factoryId)
                .attribute_line_ids(attributeLines)
                .build();

        Integer templateId = odooClient.createProductTemplate(productTemplate);
        
        val productVariant = ProductProduct.builder()
                .name(name)
                .product_tmpl_id(templateId)
                .build();
        
        return odooClient.createProductProduct(productVariant);
    }

    public Integer searchByProductTemplateIdAndSizeAndColor(Integer productTemplateId, Integer idSize, Integer idColor) {

        val product = odooClient.searchByProductTemplateIdAndSizeAndColor(
                productTemplateId,
                List.of(idSize),
                List.of(idColor),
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

    public void bomHeader(String input) throws Exception {

        val root = objectMapper.readValue(input, CdcBom.class);
        val attributeSizeId = this.searchVariantMaterialId(SIZE);
        val attributeColorId = this.searchVariantMaterialId(COLOR);

        if (attributeSizeId == null) {
            throw new RuntimeException("Size attribute not found in Odoo. Please create the 'size' attribute first.");
        }
        if (attributeColorId == null) {
            throw new RuntimeException("Color attribute not found in Odoo. Please create the 'color' attribute first.");
        }

        for (ColorVariant colorVariant : root.style.colors) {
            Integer sizeId = this.searchIdValueVariant(colorVariant.size, attributeSizeId.toString());
            Integer colorId = this.searchIdValueVariant(colorVariant.color, attributeColorId.toString());

            if (sizeId == null || sizeId == 0) {
                sizeId = this.newVariantMaterial(colorVariant.size, attributeSizeId);
            }

            if (colorId == null || colorId == 0) {
                colorId = this.newVariantMaterial(colorVariant.color, attributeColorId);
            }

            val styleName = root.customer.name + " " + root.style.name;

            Integer productTemplateId = searchProductTemplateByNameAndCompanyId(styleName, this.factoryId);

            if (productTemplateId == null || productTemplateId == 0) {
                val finishedProductTemplate = ProductTemplate.builder()
                        .name(styleName)
                        .type(CONSU)
                        .categ_id(5) // Categoria: Producto Terminado
                        .uom_id(1)  // Unidad de medida: Unidad
                        .company_id(this.factoryId)
                        .build();

                productTemplateId = odooClient.createProductTemplate(finishedProductTemplate);
            }

            Integer finishedProductId = searchByProductTemplateIdAndSizeAndColor(productTemplateId, sizeId, colorId);

            if (finishedProductId == null || finishedProductId == 0) {
                finishedProductId = this.createFinishedProduct(
                        styleName,
                        attributeSizeId,
                        sizeId,
                        attributeColorId,
                        colorId);
            }

            if (colorVariant.bom != null && colorVariant.bom.type != null && colorVariant.bom.type.name.equals("THREAD")) {

                if (colorVariant.bom.type.lines != null) {
                    for (BomLine line : colorVariant.bom.type.lines) {
                        Integer idMaterialOdoo = this.searchMaterialByCode(line.default_code);
                        if (idMaterialOdoo == null || idMaterialOdoo == 0) {
                            Integer idCategoriaHilo = this.searchCategoryThread(line.master_id);
                            if (idCategoriaHilo == null || idCategoriaHilo == 0) {
                                idCategoriaHilo = this.newCategoryThread(line.master_id);
                            }

                            Integer vendorId = this.searchSupplier(line.vendor);
                            if (vendorId == null || vendorId == 0) {
                                vendorId = this.newVendor(line.vendor);
                            }

                            Integer uomId = this.searchUnitOfMeasure(line.measure);

                            idMaterialOdoo = this.newMaterialHilo(
                                    line.name, uomId, idCategoriaHilo, line.default_code, this.factoryId, vendorId);
                        }

                        line.setProduct_id(idMaterialOdoo);
                    }

                    this.newBOM(finishedProductId, productTemplateId, colorVariant.bom.type.lines);
                }
            }
        }
    }

    private Integer searchProductTemplateByNameAndCompanyId(String styleName, Integer factoryId) {
        val productTemplate = odooClient.searchProductTemplateByNameAndCompanyId(styleName, factoryId);
        return productTemplate != null ? productTemplate.getId() : null;
    }
}
