package com.minedu.planificacion.firma.infrastructure.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(1)
public class RequestResponseLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestResponseLoggingFilter.class);
    private final ObjectMapper objectMapper;

    public RequestResponseLoggingFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        ContentCachingRequestWrapper requestWrapper = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(requestWrapper, responseWrapper);
        } finally {
            long time = System.currentTimeMillis() - start;
            logRequest(requestWrapper);
            logResponse(responseWrapper, time);
            responseWrapper.copyBodyToResponse();
        }
    }

    private void logRequest(HttpServletRequest request) {
        log.info("REQUEST {} {}", request.getMethod(), request.getRequestURI());
    }

    private void logResponse(ContentCachingResponseWrapper responseWrapper, long time) {
        String body = new String(responseWrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
        String formatted = formatJson(body);
        if (!formatted.isEmpty()) {
            log.info("RESPONSE status={}, time={}ms\n{}", responseWrapper.getStatus(), time, formatted);
        } else {
            log.info("RESPONSE status={}, time={}ms", responseWrapper.getStatus(), time);
        }
    }

    private String formatJson(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        try {
            Object json = objectMapper.readValue(body, Object.class);
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(json);
        } catch (Exception e) {
            return body;
        }
    }
}
