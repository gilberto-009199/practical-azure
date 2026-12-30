package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue;

import java.util.List;

import com.azure.core.util.BinaryData;
import com.azure.storage.queue.models.QueueMessageItem;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service.ChatConsumer;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service.ChatQueue;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage_queue.service.QueuedMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:chattest;DB_CLOSE_DELAY=-1",
        "chat.queue.poll-delay-ms=3600000"})
@AutoConfigureMockMvc
class ChatFlowTests {
    @Autowired MockMvc mvc;
    @Autowired ChatConsumer consumer;
    @Autowired ObjectMapper mapper;
    @MockitoBean ChatQueue queue;

    @Test
    void sentMessageIsSavedOnceAfterBeingConsumed() throws Exception {
        mvc.perform(post("/api/messages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\" Ana \",\"message\":\" Olá \"}"))
                .andExpect(status().isAccepted());
        ArgumentCaptor<QueuedMessage> sent = ArgumentCaptor.forClass(QueuedMessage.class);
        verify(queue).send(sent.capture());
        QueueMessageItem item = new QueueMessageItem().setMessageId("1").setPopReceipt("p")
                .setBody(BinaryData.fromString(mapper.writeValueAsString(sent.getValue())));
        // a fila pode entregar a mesma mensagem mais de uma vez
        when(queue.receive()).thenReturn(List.of(item, item));

        consumer.consume();

        mvc.perform(get("/api/messages"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("Ana"))
                .andExpect(jsonPath("$[0].message").value("Olá"));
    }
}
