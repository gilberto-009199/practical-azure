package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.websocket;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.database.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {
    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper mapper;

    public ChatWebSocketHandler(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), new ConcurrentWebSocketSessionDecorator(session, 10000, 65536));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
    }

    public void broadcast(ChatMessage message) {
        TextMessage payload = new TextMessage(mapper.writeValueAsString(message));
        sessions.forEach((id, session) -> {
            try {
                session.sendMessage(payload);
            } catch (IOException | IllegalStateException ex) {
                sessions.remove(id);
                log.warn("Falha ao enviar mensagem pela conexão WebSocket: {}", ex.getClass().getSimpleName());
                try {
                    session.close(CloseStatus.SERVER_ERROR);
                } catch (IOException closeError) {
                    log.warn("Falha ao encerrar conexão WebSocket: {}", closeError.getClass().getSimpleName());
                }
            }
        });
    }
}
