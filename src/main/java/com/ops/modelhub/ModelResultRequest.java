package com.ops.modelhub;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record ModelResultRequest(@NotBlank String claimToken, @NotBlank String body, @PositiveOrZero long durationMs,
                                 @PositiveOrZero long tokenCount, @DecimalMin("0.0") BigDecimal cost) {
}
