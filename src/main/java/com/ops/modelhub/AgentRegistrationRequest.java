package com.ops.modelhub;

import jakarta.validation.constraints.NotBlank;

public record AgentRegistrationRequest(@NotBlank String name, @NotBlank String modelName) {
}
