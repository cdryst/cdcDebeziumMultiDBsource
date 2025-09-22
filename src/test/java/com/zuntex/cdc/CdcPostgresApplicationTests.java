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
import com.zuntex.cdc.route.CdcFenixProcessor;
import lombok.val;
import org.apache.camel.Exchange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CdcPostgresApplicationTests {

    String bomJson;
    String poJson;

    OdooFenixService odooFenixService;

    @BeforeEach
    void setUp() {
        bomJson = loadFileToString("bom.json");
        poJson = loadFileToString("cpo.json");
    }

    private String loadFileToString(String file) {
        String contents = "{}";
        var classLoader = getClass().getClassLoader();
        try (var inputStream = classLoader.getResourceAsStream(file)) {
            if (inputStream != null) {
                contents = new String(inputStream.readAllBytes());
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return contents;
    }

    @Test
    void testBomProcessing() throws Exception {
        //Given
        val odooClient = mock(OdooClient.class);
        val tracingService = mock(CdcTracingService.class);
        val metricsService = mock(CdcMetricsService.class);
        odooFenixService = new OdooFenixService(odooClient, 2, 1, tracingService, metricsService);
        
        // Mock ProductAttribute
        ProductAttribute mockAttribute = ProductAttribute.builder().id(1).build();
        when(odooClient.searchProductAttributeByName(anyString())).thenReturn(mockAttribute);
        
        // Mock ProductAttributeValue
        ProductAttributeValue mockAttributeValue = ProductAttributeValue.builder().id(10).build();
        when(odooClient.searchProductAttributeValueByNameAndAttributeId(anyString(), anyInt())).thenReturn(mockAttributeValue);
        
        // Mock ProductTemplate - Fix: use any() instead of anyInt() to allow null values
        ProductTemplate mockProductTemplate = ProductTemplate.builder().id(100).build();
        when(odooClient.searchProductTemplateByNameAndCompanyId(anyString(), any())).thenReturn(mockProductTemplate);

        // Mock ProductProduct - Fix: match actual call signature (templateId, attributeValueIds, companyId)
        ProductProduct mockProduct = ProductProduct.builder().id(200).build();
        when(odooClient.findProductVariant(anyInt(), anyList(), any())).thenReturn(mockProduct);
        when(odooClient.searchProductByDefaultCodeAndCompanyId(anyString(), any())).thenReturn(mockProduct);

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

    @Test
    void testHandlePoEvent() throws Exception {
        // Given
        val odooClient = mock(OdooClient.class);
        val tracingService = mock(CdcTracingService.class);
        val metricsService = mock(CdcMetricsService.class);
        val odooFenixService = new OdooFenixService(odooClient, 2, 1, tracingService, metricsService);
        
        // Create CdcFenixProcessor with mocked dependencies
        val processor = new CdcFenixProcessor(odooFenixService, tracingService, metricsService);

        // Mock Exchange
        val exchange = mock(Exchange.class);
        val message = mock(org.apache.camel.Message.class);
        when(exchange.getIn()).thenReturn(message);
        when(message.getBody(Map.class)).thenReturn(Map.of(
            "id", "123",
            "status", "A",
            "json_data", poJson
        ));
        when(message.getHeader("CamelDebeziumKey")).thenReturn("123");
        when(message.getHeader("CamelDebeziumSourceMetadata", Map.class)).thenReturn(Map.of("table", "po_po"));
        when(message.getHeaders()).thenReturn(Map.of("CamelDebeziumOperation", "c"));
        
        // Mock OdooFenixService dependencies
        // Mock ResPartner for customer search
        ResPartner mockCustomer = ResPartner.builder().id(100).build();
        when(odooClient.searchCustomerByName(anyString())).thenReturn(mockCustomer);
        
        // Mock ProductTemplate for style search - Fix: use any() to allow null companyId
        ProductTemplate mockProductTemplate = ProductTemplate.builder().id(200).build();
        when(odooClient.searchProductTemplateByNameAndCompanyId(anyString(), any())).thenReturn(mockProductTemplate);
        
        // Mock ProductAttribute for size and color
        ProductAttribute mockSizeAttribute = ProductAttribute.builder().id(1).build();
        ProductAttribute mockColorAttribute = ProductAttribute.builder().id(2).build();
        when(odooClient.searchProductAttributeByName("talla")).thenReturn(mockSizeAttribute);
        when(odooClient.searchProductAttributeByName("color")).thenReturn(mockColorAttribute);
        
        // Mock ProductAttributeValue for size and color variants
        ProductAttributeValue mockSizeVariant = ProductAttributeValue.builder().id(10).build();
        ProductAttributeValue mockColorVariant = ProductAttributeValue.builder().id(20).build();
        when(odooClient.searchProductAttributeValueByNameAndAttributeId(anyString(), anyInt()))
            .thenReturn(mockSizeVariant)
            .thenReturn(mockColorVariant);
        
        // Mock ProductProduct for variant search - Fix: use any() for companyId to allow null
        ProductProduct mockProductVariant = ProductProduct.builder().id(300).build();
        when(odooClient.findProductVariant(anyInt(), anyList(), any())).thenReturn(mockProductVariant);
        
        // Mock SalesOrder creation (changed from PurchaseOrder)
        when(odooClient.createSalesOrder(any(com.zuntex.cdc.odoo.model.SalesOrder.class))).thenReturn(400);
        
        // When
        processor.process(exchange);
        
        // Then
        verify(odooClient, times(1)).searchCustomerByName("STUSSY");
        verify(odooClient, times(1)).searchProductTemplateByNameAndCompanyId("STUSSY A727_SP23_CAN", null);
        verify(odooClient, times(2)).searchProductAttributeByName(anyString());
        verify(odooClient, times(4)).searchProductAttributeValueByNameAndAttributeId(anyString(), anyInt());
        verify(odooClient, times(2)).findProductVariant(anyInt(), anyList(), any());
        verify(odooClient, times(1)).createSalesOrder(any(com.zuntex.cdc.odoo.model.SalesOrder.class));
        
        // Verify metrics and tracing calls
        verify(metricsService, times(1)).recordCdcRecordStart(eq("123"), eq("po_po"), eq("create"));
        verify(metricsService, times(1)).recordCdcEventSuccess(eq("123"), eq("po_po"), eq("create"));
        verify(metricsService, times(1)).recordOdooOperationSuccess(eq("process_po"), eq("123"));
        verify(tracingService, times(1)).addBusinessContext(eq("123"), any(Map.class));
    }

    @Test
    void testHandlePoEventWithNonApprovedStatus() throws Exception {
        // Given
        val odooClient = mock(OdooClient.class);
        val tracingService = mock(CdcTracingService.class);
        val metricsService = mock(CdcMetricsService.class);
        val odooFenixService = new OdooFenixService(odooClient, 2, 1, tracingService, metricsService);
        
        val processor = new CdcFenixProcessor(odooFenixService, tracingService, metricsService);

        val exchange = mock(Exchange.class);
        val message = mock(org.apache.camel.Message.class);
        when(exchange.getIn()).thenReturn(message);
        when(message.getBody(Map.class)).thenReturn(Map.of(
                "id", "123",
                "status", "X",
                "json_data", poJson
        ));
        when(message.getHeader("CamelDebeziumKey")).thenReturn("123");
        when(message.getHeader("CamelDebeziumSourceMetadata", Map.class)).thenReturn(Map.of("table", "po_po"));
        when(message.getHeaders()).thenReturn(Map.of("CamelDebeziumOperation", "c"));
        
        // When
        processor.process(exchange);
        
        // Then - should skip processing and record skipped metrics
        verify(odooClient, times(0)).searchCustomerByName(anyString());
        verify(odooClient, times(0)).createSalesOrder(any(com.zuntex.cdc.odoo.model.SalesOrder.class));
        verify(metricsService, times(1)).recordCdcRecordStart(eq("123"), eq("po_po"), eq("create"));
        verify(metricsService, times(1)).recordCdcEventSkipped(eq("123"), eq("po_po"), eq("approval_status_not_approved"));
        verify(metricsService, times(1)).recordCdcEventSuccess(anyString(), anyString(), anyString());
    }
}
