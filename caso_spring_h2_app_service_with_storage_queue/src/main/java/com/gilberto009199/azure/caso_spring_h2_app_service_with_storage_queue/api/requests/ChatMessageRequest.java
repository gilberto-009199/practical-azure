package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.api.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatMessageRequest(
        @NotBlank(message = "Informe seu nome.")
        @Size(max = 80, message = "O nome deve ter no máximo 80 caracteres.") String username,
        @NotBlank(message = "Digite uma mensagem.")
        @Size(max = 2000, message = "A mensagem deve ter no máximo 2000 caracteres.") String message) {
}
