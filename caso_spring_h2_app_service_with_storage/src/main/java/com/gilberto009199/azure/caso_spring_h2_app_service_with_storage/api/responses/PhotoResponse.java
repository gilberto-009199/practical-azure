package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.responses;

import java.time.Instant;

public record PhotoResponse(Long id, String description, Instant createdAt, boolean deleted, String uriBlob) {
}
