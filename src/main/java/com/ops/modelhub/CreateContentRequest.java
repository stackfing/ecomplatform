package com.ops.modelhub;

import jakarta.validation.constraints.NotBlank;

public record CreateContentRequest(@NotBlank String title, ContentType type, String targetKeyword,
                                   String targetPage, Long productId, Long promptTemplateId,
                                   java.util.List<@NotBlank String> models) {
}
