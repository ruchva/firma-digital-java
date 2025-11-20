package com.minedu.planificacion.firma;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableConfigurationProperties
@EnableAsync
public class FirmaJavaApplication {

    public static void main(String[] args) {
        SpringApplication.run(FirmaJavaApplication.class, args);
    }
}
