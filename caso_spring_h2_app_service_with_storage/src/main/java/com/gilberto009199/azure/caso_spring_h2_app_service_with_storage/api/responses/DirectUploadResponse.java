package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.responses;

import java.time.Instant;
import java.util.UUID;

public record DirectUploadResponse(UUID uploadId, String uploadUrl, Instant expiresAt) {
}
