package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public record PhotoRequest(
        @NotBlank(message = "Informe a descrição.")
        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")
        String description,
        @NotNull(message = "Selecione uma foto.")
        MultipartFile file) {
}
