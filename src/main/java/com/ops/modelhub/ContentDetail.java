package com.ops.modelhub;

import java.util.List;

public record ContentDetail(ContentItem content, List<VariantScoreView> versions) {
    public VariantScoreView selected() {
        if (content.getSelectedVariantId() == null) return null;
        return versions.stream().filter(view -> view.variant().getId().equals(content.getSelectedVariantId()))
                .findFirst().orElse(null);
    }
}
