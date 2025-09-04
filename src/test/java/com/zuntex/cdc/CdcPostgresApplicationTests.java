package com.zuntex.cdc;

import com.zuntex.cdc.odoo.OdooClient;
import com.zuntex.cdc.odoo.OdooService;
import com.zuntex.cdc.odoo.model.Bom;
import com.zuntex.cdc.odoo.model.Category;
import com.zuntex.cdc.odoo.model.ProductAttribute;
import com.zuntex.cdc.odoo.model.ProductAttributeValue;
import com.zuntex.cdc.odoo.model.ProductProduct;
import com.zuntex.cdc.odoo.model.ProductTemplate;
import com.zuntex.cdc.odoo.model.ResPartner;
import com.zuntex.cdc.odoo.model.UnitOfMeasure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CdcPostgresApplicationTests {

    String bomJson;

    OdooService odooService;

    @BeforeEach
    void setUp() {
        var classLoader = getClass().getClassLoader();
        try (var inputStream = classLoader.getResourceAsStream("bom.json")) {
            if (inputStream == null) {
                throw new IllegalArgumentException("file not found! " + "bom.json");
            } else {
                bomJson = new String(inputStream.readAllBytes());
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testBomProcessing() throws Exception {
        //Given
        OdooClient odooClient = org.mockito.Mockito.mock(OdooClient.class);
        odooService = new OdooService(odooClient, 2, "1");
        
        // Mock ProductAttribute
        ProductAttribute mockAttribute = new ProductAttribute();
        mockAttribute.setId(1);
        when(odooClient.searchProductAttributeByName(anyString())).thenReturn(mockAttribute);
        
        // Mock ProductAttributeValue
        ProductAttributeValue mockAttributeValue = ProductAttributeValue.builder().id(10).build();
        when(odooClient.searchProductAttributeValueByNameAndAttributeId(anyString(), anyInt())).thenReturn(mockAttributeValue);
        
        // Mock ProductTemplate - Fix: use any() instead of anyInt() to allow null values
        ProductTemplate mockProductTemplate = ProductTemplate.builder().id(100).build();
        when(odooClient.searchProductTemplateByNameAndCompanyId(anyString(), any())).thenReturn(mockProductTemplate);

        // Mock ProductProduct
        ProductProduct mockProduct = ProductProduct.builder().id(200).build();
        when(odooClient.searchByProductTemplateIdAndSizeAndColor(anyInt(), anyList(), anyList(), any())).thenReturn(mockProduct);
        when(odooClient.searchProductByDefaultCodeAndCompanyId(anyString(), any())).thenReturn(mockProduct); // Return null to trigger creation

        // Mock Bom
        when(odooClient.createBom(any(Bom.class))).thenReturn(500);

        //When
        odooService.bomHeader(bomJson);
        
        //Then - verify that the method completed without exceptions
		verify(odooClient, times(0)).createProductAttributeValue(any(ProductAttributeValue.class));
		verify(odooClient, times(2)).searchProductAttributeByName(anyString());
		verify(odooClient, times(0)).createCategory(any(Category.class));
		verify(odooClient, times(0)).createResPartner(any(ResPartner.class));
		verify(odooClient, times(6)).createBom(any(Bom.class));
    }

    @Test
    void testBomCreationToOdoo() throws Exception {
        OdooClient odooClient = new OdooClient("https://zuntexapparel.com/", "zuntex", "fb4a7ae95678260a0f5d5553fe98e1b19095bc9a", "hugo@espartan.net");
        odooService = new OdooService(odooClient, 2, "1");

        odooService.bomHeader(bomJson);
    }
}
