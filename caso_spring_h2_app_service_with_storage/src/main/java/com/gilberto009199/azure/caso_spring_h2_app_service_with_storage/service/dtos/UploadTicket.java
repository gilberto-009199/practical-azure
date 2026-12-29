package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos;


import java.time.Instant;
import java.util.UUID;

public record UploadTicket(UUID uploadId, String uploadUrl, Instant expiresAt) {
}