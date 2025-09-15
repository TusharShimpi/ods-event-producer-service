package com.example.odsproducer.security;

import com.example.odsproducer.model.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class AuthFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;
    private final Map<String, String> channelTokens;

    public AuthFilter(ObjectMapper objectMapper,
                     @Value("${app.auth.tokens.ivr:ivr-token-123}") String ivrToken,
                     @Value("${app.auth.tokens.voicebot:voicebot-token-123}") String voicebotToken,
                     @Value("${app.auth.tokens.voiceagent:voiceagent-token-123}") String voiceagentToken,
                     @Value("${app.auth.tokens.chatbot:chatbot-token-123}") String chatbotToken,
                     @Value("${app.auth.tokens.chat:chat-token-123}") String chatToken) {
        this.objectMapper = objectMapper;
        this.channelTokens = Map.of(
            "IVR", ivrToken,
            "VOICE_BOT", voicebotToken,
            "VOICE_AGENT", voiceagentToken,
            "CHAT_BOT", chatbotToken,
            "CHAT", chatToken
        );
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
        
        String path = request.getRequestURI();
        if (path.equals("/actuator/health")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");
        String correlationId = getOrCreateCorrelationId(request);
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            sendUnauthorizedResponse(response, "Missing or invalid Authorization header", correlationId);
            return;
        }

        String token = authHeader.substring(7);
        String channel = extractChannelFromPath(path);
        
        if (channel != null && !isValidTokenForChannel(token, channel)) {
            sendUnauthorizedResponse(response, "Invalid token for channel: " + channel, correlationId);
            return;
        }

        UsernamePasswordAuthenticationToken authentication = 
            new UsernamePasswordAuthenticationToken(token, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        request.setAttribute("correlationId", correlationId);
        filterChain.doFilter(request, response);
    }

    private String extractChannelFromPath(String path) {
        if (path.contains("/events/ivr")) return "IVR";
        if (path.contains("/events/voicebot")) return "VOICE_BOT";
        if (path.contains("/events/voiceagent")) return "VOICE_AGENT";
        if (path.contains("/events/chatbot")) return "CHAT_BOT";
        if (path.contains("/events/chat")) return "CHAT";
        return null;
    }

    private boolean isValidTokenForChannel(String token, String channel) {
        String expectedToken = channelTokens.get(channel);
        return expectedToken != null && expectedToken.equals(token);
    }

    private String getOrCreateCorrelationId(HttpServletRequest request) {
        String correlationId = request.getHeader("X-Correlation-ID");
        return correlationId != null ? correlationId : UUID.randomUUID().toString();
    }

    private void sendUnauthorizedResponse(HttpServletResponse response, String message, String correlationId) 
            throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        
        ErrorResponse errorResponse = ErrorResponse.builder()
                .error("Unauthorized")
                .message(message)
                .code("AUTH_001")
                .timestamp(Instant.now())
                .correlationId(correlationId)
                .build();
        
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
}
