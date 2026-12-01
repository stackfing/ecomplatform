package com.ops.web;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextDiffServiceTest {
    private final TextDiffService service = new TextDiffService();

    @Test
    void marksChangedWordsAndPreservesSharedText() {
        var result = service.diff("A warm scarf", "A soft scarf");
        assertThat(result).filteredOn(part -> part.kind().equals("same"))
                .anyMatch(part -> part.text().contains("A "));
        assertThat(result).anyMatch(part -> part.kind().equals("delete") && part.text().contains("warm"));
        assertThat(result).anyMatch(part -> part.kind().equals("insert") && part.text().contains("soft"));
    }

    @Test
    void handlesEmptyInput() {
        assertThat(service.diff(null, "new")).anyMatch(part -> part.kind().equals("insert") && part.text().equals("new"));
    }
}
