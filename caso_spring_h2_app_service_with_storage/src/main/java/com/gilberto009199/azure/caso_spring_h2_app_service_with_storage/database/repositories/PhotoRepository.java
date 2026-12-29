package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.database.repositories;

import java.util.List;
import java.util.Optional;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.database.entities.PhotoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhotoRepository extends JpaRepository<PhotoEntity, Long> {
    List<PhotoEntity> findAllByDeletedFalseOrderByCreatedAtDesc();
    Optional<PhotoEntity> findByIdAndDeletedFalse(Long id);
}
