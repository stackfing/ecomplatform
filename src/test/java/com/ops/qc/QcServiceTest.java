package com.ops.qc;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static com.ops.qc.QcTestFixtures.rule;

class QcServiceTest {
    private final QcRuleRepository repository = mock(QcRuleRepository.class);
    private final QcService service = new QcService(repository);

    @Test
    void bannedWordIsHardRejection() {
        when(repository.findByEnabledTrue()).thenReturn(List.of(rule(QcRule.RuleType.BANNED_WORD, "100% safe")));
        QcResult result = service.inspect("This product is 100% safe.", List.of());
        assertThat(result.compliant()).isFalse();
        assertThat(result.findings()).anyMatch(finding -> finding.startsWith("BANNED_WORD"));
    }

    @Test
    void aiPhrasesReduceHumanScore() {
        when(repository.findByEnabledTrue()).thenReturn(List.of(rule(QcRule.RuleType.AI_PHRASE, "delve into")));
        QcResult result = service.inspect("We delve into practical fabric care.", List.of());
        assertThat(result.compliant()).isTrue();
        assertThat(result.humanScore()).isEqualTo(85);
    }

    @Test
    void sanitizerRemovesActiveHtmlWithoutRemovingSafeStructure() {
        String sanitized = service.sanitizeHtml("<h2>Safe</h2><a href=\"https://example.com\">Link</a>" +
                "<img src=\"https://example.com/a.jpg\" onerror=\"alert(1)\"><script>alert(1)</script><p onclick=\"alert(1)\">Text</p>");
        assertThat(sanitized).contains("<h2>Safe</h2>", "https://example.com", "Text");
        assertThat(sanitized).doesNotContain("<script", "onerror", "onclick");
    }

    @Test
    void duplicateContentIsDetected() {
        when(repository.findByEnabledTrue()).thenReturn(List.of());
        String content = "A sufficiently long paragraph with several unique words for a stable similarity comparison.";
        QcResult result = service.inspect(content, List.of(content));
        assertThat(result.duplicateRatio()).isEqualTo(1.0);
        assertThat(result.findings()).anyMatch(finding -> finding.startsWith("DUPLICATE"));
    }
}
