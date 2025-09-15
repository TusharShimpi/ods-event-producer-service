package com.example.odsproducer.kafka;

import com.example.odsproducer.model.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.RecordMetadata;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaProducerServiceTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private KafkaProducerService kafkaProducerService;

    private Event testEvent;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(kafkaProducerService, "topicName", "test-topic");
        
        testEvent = Event.builder()
                .eventId(UUID.randomUUID())
                .conversationId(UUID.randomUUID())
                .interactionId(UUID.randomUUID())
                .channel("IVR")
                .eventType("CHANNEL_INITIATED")
                .eventTime(Instant.now())
                .eventContent(Map.of("customData", "test"))
                .build();
    }

    @Test
    void publishEvent_ValidEvent_PublishesToKafka() {
        CompletableFuture<SendResult<String, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        CompletableFuture<SendResult<String, Object>> result = kafkaProducerService.publishEvent(testEvent);

        assertNotNull(result);
        verify(kafkaTemplate).send(eq("test-topic"), eq(testEvent.getConversationId().toString()), eq(testEvent));
    }

    @Test
    void publishEvent_UsesConversationIdAsPartitionKey() {
        CompletableFuture<SendResult<String, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        kafkaProducerService.publishEvent(testEvent);

        verify(kafkaTemplate).send(eq("test-topic"), eq(testEvent.getConversationId().toString()), eq(testEvent));
    }

    @Test
    void publishEventSync_ValidEvent_PublishesToKafkaSync() throws Exception {
        SendResult<String, Object> mockResult = mock(SendResult.class);
        RecordMetadata mockMetadata = mock(RecordMetadata.class);
        when(mockResult.getRecordMetadata()).thenReturn(mockMetadata);
        when(mockMetadata.partition()).thenReturn(0);
        
        CompletableFuture<SendResult<String, Object>> future = CompletableFuture.completedFuture(mockResult);
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        assertDoesNotThrow(() -> kafkaProducerService.publishEventSync(testEvent));

        verify(kafkaTemplate).send(eq("test-topic"), eq(testEvent.getConversationId().toString()), eq(testEvent));
    }

    @Test
    void publishEventSync_KafkaException_ThrowsException() {
        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();
        future.completeExceptionally(new RuntimeException("Kafka error"));
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        assertThrows(Exception.class, () -> kafkaProducerService.publishEventSync(testEvent));
    }

    @Test
    void publishEvent_MultipleEvents_UsesCorrectPartitionKeys() {
        UUID conversationId1 = UUID.randomUUID();
        UUID conversationId2 = UUID.randomUUID();
        
        Event event1 = Event.builder()
                .eventId(UUID.randomUUID())
                .conversationId(conversationId1)
                .interactionId(UUID.randomUUID())
                .channel("IVR")
                .eventType("CHANNEL_INITIATED")
                .eventTime(Instant.now())
                .build();
                
        Event event2 = Event.builder()
                .eventId(UUID.randomUUID())
                .conversationId(conversationId2)
                .interactionId(UUID.randomUUID())
                .channel("CHAT_BOT")
                .eventType("CHANNEL_CONNECTED")
                .eventTime(Instant.now())
                .build();

        CompletableFuture<SendResult<String, Object>> future = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(future);

        kafkaProducerService.publishEvent(event1);
        kafkaProducerService.publishEvent(event2);

        verify(kafkaTemplate).send(eq("test-topic"), eq(conversationId1.toString()), eq(event1));
        verify(kafkaTemplate).send(eq("test-topic"), eq(conversationId2.toString()), eq(event2));
    }
}
