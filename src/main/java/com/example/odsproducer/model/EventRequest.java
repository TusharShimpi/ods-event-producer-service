package com.example.odsproducer.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventRequest {
    
    @NotNull
    @JsonProperty("conversationId")
    private UUID conversationId;
    
    @NotNull
    @JsonProperty("interactionId")
    private UUID interactionId;
    
    @NotBlank
    @JsonProperty("channel")
    private String channel;
    
    @NotBlank
    @JsonProperty("eventType")
    private String eventType;
    
    @JsonProperty("eventContent")
    private Map<String, Object> eventContent;
}
