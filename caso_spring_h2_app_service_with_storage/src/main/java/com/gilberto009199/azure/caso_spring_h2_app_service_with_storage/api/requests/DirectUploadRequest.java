package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.requests;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DirectUploadRequest(
        @NotBlank(message = "Informe a descrição.")
        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres.")
        String description,
        @NotBlank(message = "Informe o nome do arquivo.")
        @Size(max = 255, message = "O nome do arquivo deve ter no máximo 255 caracteres.")
        String filename,
        @Min(value = 1, message = "A foto não pode estar vazia.")
        @Max(value = 10485760, message = "A foto deve ter no máximo 10 MB.")
        long size) {
}
