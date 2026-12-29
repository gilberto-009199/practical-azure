package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.mappers;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.requests.PhotoRequest;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.responses.PhotoResponse;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.responses.DirectUploadResponse;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.Photo;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.valueobjects.Description;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.database.entities.PhotoEntity;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos.UploadTicket;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PhotoMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "uriBlob", ignore = true)
    Photo toDomain(PhotoRequest request);

    Photo toDomain(PhotoEntity entity);
    PhotoEntity toEntity(Photo photo);
    PhotoResponse toResponse(Photo photo);
    DirectUploadResponse toResponse(UploadTicket ticket);

    default Description toDescription(String value) {
        return new Description(value);
    }

    default String fromDescription(Description description) {
        return description.value();
    }
}
