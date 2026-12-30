package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service;

import java.time.Duration;

import com.azure.storage.queue.QueueClient;
import com.azure.storage.queue.QueueClientBuilder;

import com.azure.storage.queue.QueueMessageEncoding;
import com.azure.storage.queue.models.QueueMessageItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class ChatQueue {
    private final String connectionString;
    private final String queueName;
    private final ObjectMapper mapper;
    private volatile QueueClient client;

    public ChatQueue(@Value("${azure.storage.queue-connection-string}") String connectionString,
                     @Value("${azure.storage.queue-name}") String queueName, ObjectMapper mapper) {
        this.connectionString = connectionString;
        this.queueName = queueName;
        this.mapper = mapper;
    }

    public void send(QueuedMessage message) {
        client().sendMessage(mapper.writeValueAsString(message));
    }

    public Iterable<QueueMessageItem> receive() {
        return client().receiveMessages(10, Duration.ofSeconds(60), null, null);
    }

    public void delete(QueueMessageItem message) {
        client().deleteMessage(message.getMessageId(), message.getPopReceipt());
    }

    private synchronized QueueClient client() {
        if (client == null) {
            if (connectionString.isBlank()) {
                throw new IllegalStateException("AZURE_STORAGE_QUEUE_CONNECTION_STRING não configurada.");
            }
            QueueClient newClient = new QueueClientBuilder().connectionString(connectionString)
                    .queueName(queueName).messageEncoding(QueueMessageEncoding.BASE64).buildClient();
            newClient.createIfNotExists();
            client = newClient;
        }
        return client;
    }
}
