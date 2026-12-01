package com.ops.seo;

import com.ops.core.job.JobService;
import com.ops.modelhub.*;
import com.ops.qc.QcService;
import com.ops.shopify.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

class ShopifyPublishingServiceTest {
    private final ModelhubService modelhub = mock(ModelhubService.class);
    private final ProductService products = mock(ProductService.class);
    private final QcService qc = mock(QcService.class);

    @Test
    void writesOnlySanitizedBodyAndCompletesSameVariant() {
        ShopifyPublishingService service = new ShopifyPublishingService(modelhub, products, mock(JobService.class), qc);
        ContentItem content = new ContentItem();
        ReflectionTestUtils.setField(content, "id", 1L);
        content.setType(ContentType.PRODUCT_PAGE);
        content.setProductId(3L);
        content.setSelectedVariantId(8L);
        content.setStatus(ContentStatus.PUBLISHING);
        content.setTitle("Safe title");
        ContentVariant variant = new ContentVariant();
        ReflectionTestUtils.setField(variant, "id", 8L);
        variant.setBody("<p onclick=\"bad()\">Raw</p>");
        when(modelhub.get(1L)).thenReturn(content);
        when(modelhub.selectedVariant(content)).thenReturn(variant);
        when(qc.sanitizeHtml(variant.getBody())).thenReturn("<p>Safe</p>");

        service.publishProductPage(1L, 8L);

        verify(products).publishContent(eq(3L), eq("Safe title"), eq("<p>Safe</p>"), eq("Safe title"), eq("Safe"));
        verify(modelhub).markPublished(1L, 8L);
    }
}
