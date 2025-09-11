package com.zuntex.cdc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuntex.cdc.observability.CdcMetricsService;
import com.zuntex.cdc.observability.CdcTracingService;
import com.zuntex.cdc.odoo.CdcFenix;
import com.zuntex.cdc.odoo.service.OdooClient;
import com.zuntex.cdc.odoo.service.OdooFenixService;
import com.zuntex.cdc.odoo.model.Bom;
import com.zuntex.cdc.odoo.model.Category;
import com.zuntex.cdc.odoo.model.ProductAttribute;
import com.zuntex.cdc.odoo.model.ProductAttributeValue;
import com.zuntex.cdc.odoo.model.ProductProduct;
import com.zuntex.cdc.odoo.model.ProductTemplate;
import com.zuntex.cdc.odoo.model.ResPartner;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CdcPostgresApplicationTests {

    String bomJson;

    OdooFenixService odooFenixService;

    @BeforeEach
    void setUp() {
        var classLoader = getClass().getClassLoader();
        try (var inputStream = classLoader.getResourceAsStream("bom.json")) {
            if (inputStream == null) {
                bomJson = "{}";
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
        val odooClient = mock(OdooClient.class);
        val tracingService = mock(CdcTracingService.class);
        val metricsService = mock(CdcMetricsService.class);
        odooFenixService = new OdooFenixService(odooClient, 2, "1", tracingService, metricsService);
        
        // Mock ProductAttribute
        ProductAttribute mockAttribute = ProductAttribute.builder().id(1).build();
        when(odooClient.searchProductAttributeByName(anyString())).thenReturn(mockAttribute);
        
        // Mock ProductAttributeValue
        ProductAttributeValue mockAttributeValue = ProductAttributeValue.builder().id(10).build();
        when(odooClient.searchProductAttributeValueByNameAndAttributeId(anyString(), anyInt())).thenReturn(mockAttributeValue);
        
        // Mock ProductTemplate - Fix: use any() instead of anyInt() to allow null values
        ProductTemplate mockProductTemplate = ProductTemplate.builder().id(100).build();
        when(odooClient.searchProductTemplateByNameAndCompanyId(anyString(), any())).thenReturn(mockProductTemplate);

        // Mock ProductProduct
        ProductProduct mockProduct = ProductProduct.builder().id(200).build();
        when (odooClient.findProductVariant(anyInt(), anyList(), anyInt())).thenReturn(mockProduct);
        when(odooClient.searchProductByDefaultCodeAndCompanyId(anyString(), any())).thenReturn(mockProduct); // Return null to trigger creation

        // Mock Bom
        when(odooClient.createBom(any(Bom.class))).thenReturn(500);

        //When
        val bom =  new ObjectMapper().readValue(bomJson, CdcFenix.class);
        odooFenixService.bomHeader(bom);
        
        //Then - verify that the method completed without exceptions
		verify(odooClient, times(0)).createProductAttributeValue(any(ProductAttributeValue.class));
		verify(odooClient, times(2)).searchProductAttributeByName(anyString());
		verify(odooClient, times(0)).createCategory(any(Category.class));
		verify(odooClient, times(0)).createResPartner(any(ResPartner.class));
		verify(odooClient, times(6)).createBom(any(Bom.class));
    }
}
