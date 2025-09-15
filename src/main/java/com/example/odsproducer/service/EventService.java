package com.example.odsproducer.service;

import com.example.odsproducer.kafka.KafkaProducerService;
import com.example.odsproducer.model.Event;
import com.example.odsproducer.model.EventRequest;
import com.example.odsproducer.validation.EventValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class EventService {

    private final EventValidator eventValidator;
    private final KafkaProducerService kafkaProducerService;

    public EventService(EventValidator eventValidator, KafkaProducerService kafkaProducerService) {
        this.eventValidator = eventValidator;
        this.kafkaProducerService = kafkaProducerService;
    }

    public List<String> validateEvent(EventRequest eventRequest) {
        return eventValidator.validateEvent(eventRequest);
    }

    public CompletableFuture<SendResult<String, Object>> processEvent(EventRequest eventRequest, String correlationId) {
        log.info("Processing event - Channel: {}, EventType: {}, CorrelationId: {}", 
                eventRequest.getChannel(), eventRequest.getEventType(), correlationId);

        Event event = Event.builder()
                .eventId(UUID.randomUUID())
                .conversationId(eventRequest.getConversationId())
                .interactionId(eventRequest.getInteractionId())
                .channel(eventRequest.getChannel().toUpperCase())
                .eventType(eventRequest.getEventType().toUpperCase())
                .eventTime(Instant.now())
                .eventContent(eventRequest.getEventContent())
                .build();

        return kafkaProducerService.publishEvent(event);
    }

    public void processEventSync(EventRequest eventRequest, String correlationId) throws Exception {
        log.info("Processing event synchronously - Channel: {}, EventType: {}, CorrelationId: {}", 
                eventRequest.getChannel(), eventRequest.getEventType(), correlationId);

        Event event = Event.builder()
                .eventId(UUID.randomUUID())
                .conversationId(eventRequest.getConversationId())
                .interactionId(eventRequest.getInteractionId())
                .channel(eventRequest.getChannel().toUpperCase())
                .eventType(eventRequest.getEventType().toUpperCase())
                .eventTime(Instant.now())
                .eventContent(eventRequest.getEventContent())
                .build();

        kafkaProducerService.publishEventSync(event);
    }
}
