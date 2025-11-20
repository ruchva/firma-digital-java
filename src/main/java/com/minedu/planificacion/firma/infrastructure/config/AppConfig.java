package com.minedu.planificacion.firma.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import lombok.Data;

@Configuration
@ConfigurationProperties(prefix = "app")
@Validated
@Data
public class AppConfig {

    private String token;
    private S3Config s3 = new S3Config();
    private TokensConfig tokens = new TokensConfig();
    private JacobitusConfig jacobitus = new JacobitusConfig();
    private QueueConfig queue = new QueueConfig();
    private BackendConfig backend = new BackendConfig();

    @Data
    public static class S3Config {
        private String accessKey;
        private String secretKey;
        private String endpoint;
        private String region = "us-east-1";
        private String bucketName = "diplomas";
    }

    @Data
    public static class TokensConfig {
        private String bucket = "tokens";
    }

    @Data
    public static class JacobitusConfig {
        private String providerPath;
        // Valores por defecto para evitar depender del application.yml
        private String tokenDirectory = "/home/sam/Jacobitus"; // Directorio local de softokens (.p12)
        private String softoken = "softoken.p12"; // Nombre del archivo .p12 a usar como token por defecto
        private String softokenObject; // Ruta/clave en almacenamiento S3 del softoken
        private String alias; // Alias opcional del certificado
        private long timeoutMs = 60000;
        private boolean validationEnabled = true;
        private String defaultPin;
    }

    @Data
    public static class QueueConfig {
        private Key key = new Key();
        private int maxRetries = 3;

        @Data
        public static class Key {
            private String prefix = "firma-job";
        }
    }

    @Data
    public static class BackendConfig {
        private String coreApi; // ej: http://backend-core
        private String apiToken; // bearer token para backend-core
        private long timeoutMs = 30000;
    }
}
