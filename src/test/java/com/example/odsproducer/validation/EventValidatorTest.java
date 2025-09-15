package com.example.odsproducer.validation;

import com.example.odsproducer.model.EventRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class EventValidatorTest {

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private EventValidator eventValidator;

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
        
        eventValidator.init();
    }

    @Test
    void validateEvent_ValidRequest_ReturnsNoErrors() {
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        assertTrue(errors.isEmpty());
    }

    @Test
    void validateEvent_MissingConversationId_ReturnsError() {
        validEventRequest.setConversationId(null);
        
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("conversationId")));
    }

    @Test
    void validateEvent_MissingInteractionId_ReturnsError() {
        validEventRequest.setInteractionId(null);
        
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("interactionId")));
    }

    @Test
    void validateEvent_InvalidChannel_ReturnsError() {
        validEventRequest.setChannel("INVALID_CHANNEL");
        
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("Invalid channel")));
    }

    @Test
    void validateEvent_InvalidEventType_ReturnsError() {
        validEventRequest.setEventType("INVALID_EVENT_TYPE");
        
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("Invalid eventType")));
    }

    @Test
    void validateEvent_EmptyChannel_ReturnsError() {
        validEventRequest.setChannel("");
        
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("channel is required")));
    }

    @Test
    void validateEvent_EmptyEventType_ReturnsError() {
        validEventRequest.setEventType("");
        
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("eventType is required")));
    }

    @Test
    void validateEvent_AllValidChannels_ReturnsNoErrors() {
        String[] validChannels = {"IVR", "VOICE_BOT", "VOICE_AGENT", "CHAT_BOT", "CHAT"};
        
        for (String channel : validChannels) {
            validEventRequest.setChannel(channel);
            List<String> errors = eventValidator.validateEvent(validEventRequest);
            assertTrue(errors.isEmpty(), "Channel " + channel + " should be valid");
        }
    }

    @Test
    void validateEvent_AllValidEventTypes_ReturnsNoErrors() {
        String[] validEventTypes = {
            "CHANNEL_INITIATED", "CHANNEL_CONNECTED", "CHANNEL_IN_PROGRESS",
            "CHANNEL_ON_HOLD", "CHANNEL_RESUMED", "CHANNEL_TRANSFERRED",
            "CHANNEL_ENDED", "CHANNEL_FAILED"
        };
        
        for (String eventType : validEventTypes) {
            validEventRequest.setEventType(eventType);
            List<String> errors = eventValidator.validateEvent(validEventRequest);
            assertTrue(errors.isEmpty(), "EventType " + eventType + " should be valid");
        }
    }

    @Test
    void validateEvent_CaseInsensitiveChannel_ReturnsErrors() {
        validEventRequest.setChannel("ivr");
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("Invalid channel")));
    }

    @Test
    void validateEvent_CaseInsensitiveEventType_ReturnsErrors() {
        validEventRequest.setEventType("channel_initiated");
        List<String> errors = eventValidator.validateEvent(validEventRequest);
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(error -> error.contains("Invalid eventType")));
    }
}
