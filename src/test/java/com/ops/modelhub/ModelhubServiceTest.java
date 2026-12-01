package com.ops.modelhub;

import com.ops.core.audit.AuditService;
import com.ops.core.job.JobService;
import com.ops.qc.QcService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ModelhubServiceTest {
    private ContentItemRepository contentRepository;
    private ModelhubService service;

    @BeforeEach
    void setUp() {
        contentRepository = mock(ContentItemRepository.class);
        service = new ModelhubService(contentRepository, mock(ContentVariantRepository.class), mock(ModelRunRepository.class),
                mock(EvaluationRepository.class), mock(PromptTemplateRepository.class), mock(AgentService.class),
                mock(JobService.class), mock(ScoringService.class), mock(QcService.class), mock(AuditService.class),
                new ModelhubProperties(70, 10, 2), new com.fasterxml.jackson.databind.ObjectMapper());
    }

    @Test
    void publicationFailureRestoresApprovedState() {
        ContentItem content = content(ContentStatus.APPROVED, 8L);
        when(contentRepository.findLockedById(1L)).thenReturn(Optional.of(content));
        service.beginPublication(1L, 8L);
        assertThat(content.getStatus()).isEqualTo(ContentStatus.PUBLISHING);
        service.publicationFailed(1L, 8L, "network failure");
        assertThat(content.getStatus()).isEqualTo(ContentStatus.APPROVED);
        assertThat(content.getSelectionReason()).contains("network failure");
    }

    @Test
    void cannotChangeVariantDuringPublication() {
        ContentItem content = content(ContentStatus.PUBLISHING, 8L);
        when(contentRepository.findLockedById(1L)).thenReturn(Optional.of(content));
        assertThatThrownBy(() -> service.selectVariant(1L, 9L, "admin", "change"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("publication");
    }

    private ContentItem content(ContentStatus status, Long selectedId) {
        ContentItem content = new ContentItem();
        ReflectionTestUtils.setField(content, "id", 1L);
        content.setStatus(status);
        content.setSelectedVariantId(selectedId);
        return content;
    }
}
