package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record QueuedMessage(@NotNull UUID id, @NotBlank @Size(max = 80) String username,
                            @NotBlank @Size(max = 2000) String message) {
}
