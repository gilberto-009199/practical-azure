package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.database;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
    List<ChatMessage> findAllByOrderByCreatedAtAscIdAsc();
}
