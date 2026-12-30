package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service;

import java.time.Instant;

import com.azure.storage.queue.models.QueueMessageItem;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.database.ChatMessage;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.database.ChatMessageRepository;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.websocket.ChatWebSocketHandler;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@ConditionalOnProperty(name = "chat.queue.consumer-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class ChatConsumer {

    private final ChatQueue queue;
    private final ChatMessageRepository repository;
    private final ChatWebSocketHandler sockets;
    private final ObjectMapper mapper;
    private final Validator validator;


    @Scheduled(fixedDelayString = "${chat.queue.poll-delay-ms:3000}")
    public void consume() {
        try {
            for (QueueMessageItem item : queue.receive()) {
                try {
                    QueuedMessage message = mapper.readValue(item.getBody().toString(), QueuedMessage.class);
                    if (message == null || !validator.validate(message).isEmpty()) {
                        throw new IllegalArgumentException("Mensagem inválida na fila.");
                    }
                    ChatMessage saved = repository.findById(message.id()).orElseGet(() ->
                            repository.saveAndFlush(new ChatMessage(message.id(), message.username(),
                                    message.message(), Instant.now())));
                    sockets.broadcast(saved);
                    queue.delete(item);
                } catch (RuntimeException ex) {
                    log.error("Falha ao processar mensagem da fila (id {}): {}", item.getMessageId(),
                            ex.getClass().getSimpleName());
                }
            }
        } catch (RuntimeException ex) {
            log.error("Falha ao receber mensagens da fila: {}", ex.getClass().getSimpleName());
        }
    }
}
