package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.exceptions;

public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }
}
