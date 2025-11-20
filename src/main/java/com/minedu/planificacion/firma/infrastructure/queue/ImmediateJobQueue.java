package com.minedu.planificacion.firma.infrastructure.queue;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minedu.planificacion.firma.domain.ports.JobQueuePort;
import com.minedu.planificacion.firma.infrastructure.config.AppConfig;

@Component
public class ImmediateJobQueue implements JobQueuePort {

    private static final Logger log = LoggerFactory.getLogger(ImmediateJobQueue.class);
    private final AppConfig appConfig;
    private final ObjectMapper objectMapper;

    public ImmediateJobQueue(AppConfig appConfig, ObjectMapper objectMapper) {
        this.appConfig = appConfig;
        this.objectMapper = objectMapper;
    }

    @Override
    public String enqueue(String type, Object payload) {
        String jobId = UUID.randomUUID().toString();
        try {
            log.info("Encolando job {} type={} payload={}", jobId, type, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.info("Encolando job {} type={} payload(serialización falló)", jobId, type);
        }
        return jobId;
    }
}
