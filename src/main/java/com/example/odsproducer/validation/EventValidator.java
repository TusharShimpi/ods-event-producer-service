package com.example.odsproducer.validation;

import com.example.odsproducer.model.Channel;
import com.example.odsproducer.model.EventRequest;
import com.example.odsproducer.model.EventType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class EventValidator {

    private final ObjectMapper objectMapper;
    private JsonSchema eventSchema;

    public EventValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        try {
            JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
            ClassPathResource resource = new ClassPathResource("schemas/event-schema.json");
            if (resource.exists()) {
                try (InputStream schemaStream = resource.getInputStream()) {
                    this.eventSchema = factory.getSchema(schemaStream);
                }
            } else {
                log.warn("Event schema file not found, schema validation will be skipped");
                this.eventSchema = null;
            }
        } catch (IOException e) {
            log.error("Failed to load event schema", e);
            this.eventSchema = null;
        }
    }

    public List<String> validateEvent(EventRequest eventRequest) {
        List<String> errors = validateBasicFields(eventRequest);
        
        if (errors.isEmpty()) {
            errors.addAll(validateAgainstSchema(eventRequest));
        }
        
        return errors;
    }

    private List<String> validateBasicFields(EventRequest eventRequest) {
        List<String> errors = new java.util.ArrayList<>();

        if (eventRequest.getConversationId() == null) {
            errors.add("conversationId is required");
        }

        if (eventRequest.getInteractionId() == null) {
            errors.add("interactionId is required");
        }

        if (eventRequest.getChannel() == null || eventRequest.getChannel().trim().isEmpty()) {
            errors.add("channel is required");
        } else if (!isValidChannel(eventRequest.getChannel())) {
            errors.add("Invalid channel. Must be one of: " + 
                Arrays.stream(Channel.values()).map(Enum::name).collect(Collectors.joining(", ")));
        }

        if (eventRequest.getEventType() == null || eventRequest.getEventType().trim().isEmpty()) {
            errors.add("eventType is required");
        } else if (!isValidEventType(eventRequest.getEventType())) {
            errors.add("Invalid eventType. Must be one of: " + 
                Arrays.stream(EventType.values()).map(Enum::name).collect(Collectors.joining(", ")));
        }

        return errors;
    }

    private List<String> validateAgainstSchema(EventRequest eventRequest) {
        if (eventSchema == null) {
            log.debug("Schema validation skipped - schema not loaded");
            return List.of();
        }
        
        try {
            JsonNode eventNode = objectMapper.valueToTree(eventRequest);
            Set<ValidationMessage> validationMessages = eventSchema.validate(eventNode);
            
            return validationMessages.stream()
                    .map(ValidationMessage::getMessage)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Error validating event against schema", e);
            return List.of("Schema validation failed: " + e.getMessage());
        }
    }

    private boolean isValidChannel(String channel) {
        try {
            Channel.valueOf(channel);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean isValidEventType(String eventType) {
        try {
            EventType.valueOf(eventType);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
