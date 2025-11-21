package com.minedu.planificacion.firma.infrastructure.config;

import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class FirmaExecutorConfig {

    @Bean(name = "firmaLoteExecutor")
    public Executor firmaLoteExecutor(
            @Value("${app.firma.lote.max-threads:12}") int maxThreads,
            @Value("${app.firma.lote.queue-capacity:500}") int queueCapacity) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(maxThreads);
        executor.setMaxPoolSize(maxThreads);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("firma-lote-");
        executor.initialize();
        return executor;
    }
}
