package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.api;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.api.requests.ChatMessageRequest;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.database.ChatMessage;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.database.ChatMessageRepository;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service.ChatQueue;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service.QueuedMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final ChatQueue queue;
    private final ChatMessageRepository repository;

    @GetMapping
    public List<ChatMessage> history() {
        return repository.findAllByOrderByCreatedAtAscIdAsc();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, UUID> send(@Valid @RequestBody ChatMessageRequest request) {
        UUID id = UUID.randomUUID();
        queue.send(new QueuedMessage(id, request.username().strip(), request.message().strip()));
        return Map.of("id", id);
    }
}
