package com.example.odsproducer.service;

import com.example.odsproducer.kafka.KafkaProducerService;
import com.example.odsproducer.model.EventRequest;
import com.example.odsproducer.validation.EventValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.SendResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventValidator eventValidator;

    @Mock
    private KafkaProducerService kafkaProducerService;

    @InjectMocks
    private EventService eventService;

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
    void validateEvent_ValidRequest_ReturnsEmptyList() {
        when(eventValidator.validateEvent(validEventRequest)).thenReturn(List.of());

        List<String> errors = eventService.validateEvent(validEventRequest);

        assertTrue(errors.isEmpty());
        verify(eventValidator).validateEvent(validEventRequest);
    }

    @Test
    void validateEvent_InvalidRequest_ReturnsErrors() {
        List<String> expectedErrors = List.of("Invalid channel", "Invalid event type");
        when(eventValidator.validateEvent(validEventRequest)).thenReturn(expectedErrors);

        List<String> errors = eventService.validateEvent(validEventRequest);

        assertEquals(expectedErrors, errors);
        verify(eventValidator).validateEvent(validEventRequest);
    }

    @Test
    void processEvent_ValidRequest_PublishesToKafka() {
        String correlationId = "test-correlation-id";
        CompletableFuture<SendResult<String, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaProducerService.publishEvent(any())).thenReturn(future);

        CompletableFuture<SendResult<String, Object>> result = eventService.processEvent(validEventRequest, correlationId);

        assertNotNull(result);
        verify(kafkaProducerService).publishEvent(any());
    }

    @Test
    void processEventSync_ValidRequest_PublishesToKafkaSync() throws Exception {
        String correlationId = "test-correlation-id";

        eventService.processEventSync(validEventRequest, correlationId);

        verify(kafkaProducerService).publishEventSync(any());
    }

    @Test
    void processEventSync_KafkaException_ThrowsException() throws Exception {
        String correlationId = "test-correlation-id";
        doThrow(new RuntimeException("Kafka error")).when(kafkaProducerService).publishEventSync(any());

        assertThrows(RuntimeException.class, () -> 
            eventService.processEventSync(validEventRequest, correlationId));
    }

    @Test
    void processEvent_AllChannelTypes_CreatesCorrectEvents() {
        String[] channels = {"IVR", "VOICE_BOT", "VOICE_AGENT", "CHAT_BOT", "CHAT"};
        String correlationId = "test-correlation-id";
        
        for (String channel : channels) {
            EventRequest request = EventRequest.builder()
                    .conversationId(UUID.randomUUID())
                    .interactionId(UUID.randomUUID())
                    .channel(channel)
                    .eventType("CHANNEL_INITIATED")
                    .build();

            when(kafkaProducerService.publishEvent(any())).thenReturn(CompletableFuture.completedFuture(null));

            CompletableFuture<SendResult<String, Object>> result = eventService.processEvent(request, correlationId);

            assertNotNull(result);
        }

        verify(kafkaProducerService, times(channels.length)).publishEvent(any());
    }

    @Test
    void processEvent_AllEventTypes_CreatesCorrectEvents() {
        String[] eventTypes = {
            "CHANNEL_INITIATED", "CHANNEL_CONNECTED", "CHANNEL_IN_PROGRESS",
            "CHANNEL_ON_HOLD", "CHANNEL_RESUMED", "CHANNEL_TRANSFERRED",
            "CHANNEL_ENDED", "CHANNEL_FAILED"
        };
        String correlationId = "test-correlation-id";
        
        for (String eventType : eventTypes) {
            EventRequest request = EventRequest.builder()
                    .conversationId(UUID.randomUUID())
                    .interactionId(UUID.randomUUID())
                    .channel("IVR")
                    .eventType(eventType)
                    .build();

            when(kafkaProducerService.publishEvent(any())).thenReturn(CompletableFuture.completedFuture(null));

            CompletableFuture<SendResult<String, Object>> result = eventService.processEvent(request, correlationId);

            assertNotNull(result);
        }

        verify(kafkaProducerService, times(eventTypes.length)).publishEvent(any());
    }
}
