package com.example.odsproducer.controller;

import com.example.odsproducer.model.ApiResponse;
import com.example.odsproducer.model.EventRequest;
import com.example.odsproducer.service.EventService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> publishEvent(
            @Valid @RequestBody EventRequest eventRequest,
            HttpServletRequest request) {
        
        String correlationId = (String) request.getAttribute("correlationId");
        
        log.info("Received event request - Channel: {}, EventType: {}, CorrelationId: {}", 
                eventRequest.getChannel(), eventRequest.getEventType(), correlationId);

        List<String> validationErrors = eventService.validateEvent(eventRequest);
        if (!validationErrors.isEmpty()) {
            log.warn("Event validation failed - Errors: {}, CorrelationId: {}", validationErrors, correlationId);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Validation failed: " + String.join(", ", validationErrors), correlationId));
        }

        try {
            eventService.processEvent(eventRequest, correlationId);
            
            Map<String, Object> responseData = Map.of(
                "message", "Event published successfully",
                "conversationId", eventRequest.getConversationId(),
                "interactionId", eventRequest.getInteractionId(),
                "channel", eventRequest.getChannel(),
                "eventType", eventRequest.getEventType()
            );
            
            return ResponseEntity.ok(ApiResponse.success(responseData, correlationId));
            
        } catch (Exception e) {
            log.error("Failed to process event - CorrelationId: {}, Error: {}", correlationId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to publish event: " + e.getMessage(), correlationId));
        }
    }

    @PostMapping("/ivr")
    public ResponseEntity<ApiResponse<Map<String, Object>>> publishIvrEvent(
            @RequestBody EventRequest eventRequest,
            HttpServletRequest request) {
        eventRequest.setChannel("IVR");
        return publishEvent(eventRequest, request);
    }

    @PostMapping("/voicebot")
    public ResponseEntity<ApiResponse<Map<String, Object>>> publishVoiceBotEvent(
            @RequestBody EventRequest eventRequest,
            HttpServletRequest request) {
        eventRequest.setChannel("VOICE_BOT");
        return publishEvent(eventRequest, request);
    }

    @PostMapping("/voiceagent")
    public ResponseEntity<ApiResponse<Map<String, Object>>> publishVoiceAgentEvent(
            @RequestBody EventRequest eventRequest,
            HttpServletRequest request) {
        eventRequest.setChannel("VOICE_AGENT");
        return publishEvent(eventRequest, request);
    }

    @PostMapping("/chatbot")
    public ResponseEntity<ApiResponse<Map<String, Object>>> publishChatBotEvent(
            @RequestBody EventRequest eventRequest,
            HttpServletRequest request) {
        eventRequest.setChannel("CHAT_BOT");
        return publishEvent(eventRequest, request);
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<Map<String, Object>>> publishChatEvent(
            @RequestBody EventRequest eventRequest,
            HttpServletRequest request) {
        eventRequest.setChannel("CHAT");
        return publishEvent(eventRequest, request);
    }
}
