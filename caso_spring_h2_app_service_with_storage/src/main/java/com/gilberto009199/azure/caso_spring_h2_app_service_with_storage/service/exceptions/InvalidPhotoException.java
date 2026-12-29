package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.exceptions;

public class InvalidPhotoException extends RuntimeException {
    public InvalidPhotoException(String message) {
        super(message);
    }

    public InvalidPhotoException(String message, Throwable cause) {
        super(message, cause);
    }
}
