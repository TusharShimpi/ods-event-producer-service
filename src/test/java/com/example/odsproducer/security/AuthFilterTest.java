package com.example.odsproducer.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthFilterTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    private AuthFilter authFilter;
    private StringWriter responseWriter;

    @BeforeEach
    void setUp() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        authFilter = new AuthFilter(objectMapper, "ivr-token", "voicebot-token", 
                                   "voiceagent-token", "chatbot-token", "chat-token");
        
        responseWriter = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(responseWriter));
    }

    @Test
    void doFilterInternal_HealthEndpoint_AllowsAccess() throws Exception {
        when(request.getRequestURI()).thenReturn("/actuator/health");

        authFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(response);
    }

    @Test
    void doFilterInternal_MissingAuthHeader_ReturnsUnauthorized() throws Exception {
        when(request.getRequestURI()).thenReturn("/events");
        when(request.getHeader("Authorization")).thenReturn(null);

        authFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(401);
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void doFilterInternal_InvalidAuthHeader_ReturnsUnauthorized() throws Exception {
        when(request.getRequestURI()).thenReturn("/events");
        when(request.getHeader("Authorization")).thenReturn("Invalid header");

        authFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(401);
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void doFilterInternal_ValidTokenForIVR_AllowsAccess() throws Exception {
        when(request.getRequestURI()).thenReturn("/events/ivr");
        when(request.getHeader("Authorization")).thenReturn("Bearer ivr-token");

        authFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(request).setAttribute(eq("correlationId"), anyString());
    }

    @Test
    void doFilterInternal_InvalidTokenForIVR_ReturnsUnauthorized() throws Exception {
        when(request.getRequestURI()).thenReturn("/events/ivr");
        when(request.getHeader("Authorization")).thenReturn("Bearer wrong-token");

        authFilter.doFilterInternal(request, response, filterChain);

        verify(response).setStatus(401);
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void doFilterInternal_ValidTokenForChatBot_AllowsAccess() throws Exception {
        when(request.getRequestURI()).thenReturn("/events/chatbot");
        when(request.getHeader("Authorization")).thenReturn("Bearer chatbot-token");

        authFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(request).setAttribute(eq("correlationId"), anyString());
    }

    @Test
    void doFilterInternal_GenericEndpointWithAnyValidToken_AllowsAccess() throws Exception {
        when(request.getRequestURI()).thenReturn("/events");
        when(request.getHeader("Authorization")).thenReturn("Bearer any-token");

        authFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verify(request).setAttribute(eq("correlationId"), anyString());
    }

    @Test
    void doFilterInternal_SetsCorrelationId_WhenProvided() throws Exception {
        when(request.getRequestURI()).thenReturn("/events");
        when(request.getHeader("Authorization")).thenReturn("Bearer test-token");
        when(request.getHeader("X-Correlation-ID")).thenReturn("test-correlation-id");

        authFilter.doFilterInternal(request, response, filterChain);

        verify(request).setAttribute("correlationId", "test-correlation-id");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternal_GeneratesCorrelationId_WhenNotProvided() throws Exception {
        when(request.getRequestURI()).thenReturn("/events");
        when(request.getHeader("Authorization")).thenReturn("Bearer test-token");
        when(request.getHeader("X-Correlation-ID")).thenReturn(null);

        authFilter.doFilterInternal(request, response, filterChain);

        verify(request).setAttribute(eq("correlationId"), anyString());
        verify(filterChain).doFilter(request, response);
    }
}
