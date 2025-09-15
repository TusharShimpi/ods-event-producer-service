package com.example.odsproducer.controller;

import com.example.odsproducer.model.EventRequest;
import com.example.odsproducer.service.EventService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@WebMvcTest(controllers = EventController.class, excludeAutoConfiguration = {
    org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class
})
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EventService eventService;

    @Autowired
    private ObjectMapper objectMapper;

    private EventRequest validEventRequest;

    @BeforeEach
    void setUp() {
        validEventRequest = EventRequest.builder()
                .conversationId(UUID.randomUUID())
                .interactionId(UUID.randomUUID())
                .channel("IVR")
                .eventType("CHANNEL_INITIATED")
                .eventContent(Map.of("customData", "test"))
                .build();
    }

    @Test
    void publishEvent_ValidRequest_ReturnsSuccess() throws Exception {
        when(eventService.validateEvent(any(EventRequest.class))).thenReturn(List.of());
        when(eventService.processEvent(any(EventRequest.class), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        mockMvc.perform(post("/events")
                .header("Authorization", "Bearer test-token")
                .header("X-Correlation-ID", "test-correlation-id")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validEventRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.channel").value("IVR"))
                .andExpect(jsonPath("$.data.eventType").value("CHANNEL_INITIATED"))
                .andExpect(jsonPath("$.correlationId").value("test-correlation-id"));
    }

    @Test
    void publishEvent_ValidationErrors_ReturnsBadRequest() throws Exception {
        when(eventService.validateEvent(any(EventRequest.class)))
                .thenReturn(List.of("Invalid channel", "Invalid event type"));

        mockMvc.perform(post("/events")
                .header("Authorization", "Bearer test-token")
                .header("X-Correlation-ID", "test-correlation-id")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validEventRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed: Invalid channel, Invalid event type"));
    }

    @Test
    void publishEvent_ServiceException_ReturnsInternalServerError() throws Exception {
        when(eventService.validateEvent(any(EventRequest.class))).thenReturn(List.of());
        when(eventService.processEvent(any(EventRequest.class), anyString()))
                .thenThrow(new RuntimeException("Kafka connection failed"));

        mockMvc.perform(post("/events")
                .header("Authorization", "Bearer test-token")
                .header("X-Correlation-ID", "test-correlation-id")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validEventRequest)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Failed to publish event: Kafka connection failed"));
    }

    @Test
    void publishIvrEvent_ValidRequest_SetsChannelToIVR() throws Exception {
        when(eventService.validateEvent(any(EventRequest.class))).thenReturn(List.of());
        when(eventService.processEvent(any(EventRequest.class), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        EventRequest request = EventRequest.builder()
                .conversationId(UUID.randomUUID())
                .interactionId(UUID.randomUUID())
                .eventType("CHANNEL_INITIATED")
                .eventContent(Map.of("customData", "test"))
                .build();

        mockMvc.perform(post("/events/ivr")
                .header("Authorization", "Bearer ivr-token-123")
                .header("X-Correlation-ID", "test-correlation-id")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channel").value("IVR"));
    }

    @Test
    void publishChatBotEvent_ValidRequest_SetsChannelToChatBot() throws Exception {
        when(eventService.validateEvent(any(EventRequest.class))).thenReturn(List.of());
        when(eventService.processEvent(any(EventRequest.class), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        EventRequest request = EventRequest.builder()
                .conversationId(UUID.randomUUID())
                .interactionId(UUID.randomUUID())
                .eventType("CHANNEL_CONNECTED")
                .eventContent(Map.of("customData", "test"))
                .build();

        mockMvc.perform(post("/events/chatbot")
                .header("Authorization", "Bearer chatbot-token-123")
                .header("X-Correlation-ID", "test-correlation-id")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.channel").value("CHAT_BOT"));
    }

    @Test
    void publishEvent_MissingRequiredFields_ReturnsBadRequest() throws Exception {
        EventRequest invalidRequest = EventRequest.builder()
                .eventType("CHANNEL_INITIATED")
                .build();

        mockMvc.perform(post("/events")
                .header("Authorization", "Bearer test-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }
}
