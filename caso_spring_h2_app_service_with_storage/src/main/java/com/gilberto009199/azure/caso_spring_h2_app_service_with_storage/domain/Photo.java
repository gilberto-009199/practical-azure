package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain;

import java.time.Instant;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.exceptions.DomainException;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.valueobjects.Description;

public record Photo(Long id, Description description, Instant createdAt, boolean deleted, String uriBlob) {
    public Photo {
        if (description == null) {
            throw new DomainException("A descrição da foto é obrigatória.");
        }
    }
}
