package com.minedu.planificacion.firma.infrastructure.config;

import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.fasterxml.jackson.core.StreamWriteConstraints;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

@Configuration
public class JacksonConfig {

    @Bean
    @Primary
    ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.setLocale(Locale.US);
        mapper.configure(SerializationFeature.FAIL_ON_SELF_REFERENCES, false);
        StreamWriteConstraints constraints = StreamWriteConstraints.builder()
                .maxNestingDepth(2000)
                .build();
        mapper.getFactory().setStreamWriteConstraints(constraints);
        return mapper;
    }
}
