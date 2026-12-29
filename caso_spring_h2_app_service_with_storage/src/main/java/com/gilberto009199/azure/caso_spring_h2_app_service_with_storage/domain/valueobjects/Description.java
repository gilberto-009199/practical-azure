package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.valueobjects;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.exceptions.DomainException;

public record Description(String value) {
    public Description {
        if (value == null || value.strip().length() < 3) {
            throw new DomainException("A descrição deve ter no mínimo 3 caracteres.");
        }
        value = value.strip();
    }
}
