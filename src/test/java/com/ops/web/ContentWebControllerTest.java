package com.ops.web;

import com.ops.modelhub.ContentItem;
import com.ops.modelhub.ContentStatus;
import com.ops.modelhub.ContentType;
import com.ops.modelhub.ModelhubService;
import com.ops.seo.ShopifyPublishingService;
import com.ops.shopify.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ContentWebControllerTest {
    private ModelhubService modelhubService;
    private ContentWebController controller;

    @BeforeEach
    void setUp() {
        modelhubService = mock(ModelhubService.class);
        controller = new ContentWebController(modelhubService, mock(ProductService.class), mock(ShopifyPublishingService.class));
    }

    @Test
    void filtersTasksThatNeedReview() {
        ContentItem generating = content(ContentType.BLOG, ContentStatus.GENERATING);
        ContentItem finalized = content(ContentType.BLOG, ContentStatus.FINALIZED);
        ContentItem approved = content(ContentType.PRODUCT_PAGE, ContentStatus.APPROVED);
        when(modelhubService.recent()).thenReturn(List.of(generating, finalized, approved));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.list("review", model);

        assertThat(view).isEqualTo("contents/list");
        assertThat(model.get("contents")).isEqualTo(List.of(finalized));
        assertThat(model.get("filteredCount")).isEqualTo(1);
        assertThat(model.get("filter")).isEqualTo("review");
        assertThat(model.get("filterTitle")).isEqualTo("Needs review");
    }

    @Test
    void unknownFilterFallsBackToAllContent() {
        ContentItem productPage = content(ContentType.PRODUCT_PAGE, ContentStatus.PUBLISHED);
        when(modelhubService.recent()).thenReturn(List.of(productPage));

        ExtendedModelMap model = new ExtendedModelMap();
        controller.list("unsupported", model);

        assertThat(model.get("contents")).isEqualTo(List.of(productPage));
        assertThat(model.get("filter")).isEqualTo("all");
        assertThat(model.get("filterTitle")).isEqualTo("Review inbox");
    }

    private ContentItem content(ContentType type, ContentStatus status) {
        ContentItem content = new ContentItem();
        content.setType(type);
        content.setStatus(status);
        return content;
    }
}
