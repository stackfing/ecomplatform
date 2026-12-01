package com.ops.modelhub;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ops.qc.QcResult;
import com.ops.qc.QcService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScoringServiceTest {
    private final QcService qc = mock(QcService.class);
    private final ScoringService service = new ScoringService(qc, new ObjectMapper());

    @Test
    void storesDimensionsAndSnapshot() {
        when(qc.inspect(anyString(), anyList())).thenReturn(new QcResult(true, 90, 0, List.of()));
        ContentItem content = new ContentItem();
        content.setTargetKeyword("wool scarf");
        content.setTargetPage("https://example.com/scarf");
        ContentVariant variant = new ContentVariant();
        variant.setBody("<h1>Wool scarf</h1><p>A wool scarf is a cold-weather accessory. Source: 20% more warmth.</p>" +
                "<h2>Compare</h2><table><tr><td>Wool</td></tr></table><h2>FAQ</h2><p>Is it warm?</p>" +
                "<a href=\"https://example.com/scarf\">Scarf details</a>");
        Evaluation result = service.score(content, variant, List.of());
        assertThat(result.isCompliant()).isTrue();
        assertThat(result.getSeoScore()).isEqualTo(100);
        assertThat(result.getGeoScore()).isEqualTo(100);
        assertThat(result.getScoreSnapshot()).contains("equal-weight-v1", "duplicateRatio");
        assertThat(result.getTotalScore()).isBetween(0.0, 100.0);
    }

    @Test
    void complianceHitRemovesEligibility() {
        when(qc.inspect(anyString(), anyList())).thenReturn(new QcResult(false, 80, 0, List.of("BANNED_WORD")));
        ContentVariant variant = new ContentVariant();
        variant.setBody("Unsafe claim");
        Evaluation result = service.score(new ContentItem(), variant, List.of());
        assertThat(result.isCompliant()).isFalse();
        assertThat(result.getComplianceScore()).isZero();
    }

    @Test
    void punctuationOnlyContentHasFiniteReadability() {
        assertThat(ScoringService.readabilityScore("!!!")).isEqualTo(50);
    }
}
