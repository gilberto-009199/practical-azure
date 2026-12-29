package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos;

import java.time.Instant;

public record PendingUpload(String description, String filename, String uriBlob, Instant expiresAt) {
}