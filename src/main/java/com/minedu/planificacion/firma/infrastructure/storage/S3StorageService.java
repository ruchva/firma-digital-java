package com.minedu.planificacion.firma.infrastructure.storage;

import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.minedu.planificacion.firma.domain.ports.StoragePort;
import com.minedu.planificacion.firma.infrastructure.config.AppConfig;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

@Service
public class S3StorageService implements StoragePort {

    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);
    private final AppConfig appConfig;

    public S3StorageService(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    private S3Client client() {
        AppConfig.S3Config s3 = appConfig.getS3();
        AwsBasicCredentials credentials = AwsBasicCredentials.create(s3.getAccessKey(), s3.getSecretKey());
        S3Configuration serviceConfig = S3Configuration.builder().chunkedEncodingEnabled(false).build();
        return S3Client.builder()
                .endpointOverride(URI.create(s3.getEndpoint()))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .region(Region.of(s3.getRegion()))
                .forcePathStyle(true)
                .serviceConfiguration(serviceConfig)
                .build();
    }

    private S3Presigner presigner() {
        AppConfig.S3Config s3 = appConfig.getS3();
        AwsBasicCredentials credentials = AwsBasicCredentials.create(s3.getAccessKey(), s3.getSecretKey());
        return S3Presigner.builder()
                .endpointOverride(URI.create(s3.getEndpoint()))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .region(Region.of(s3.getRegion()))
                .build();
    }

    @Override
    public File download(String bucket, String key) {
        File temp = createTempFile(key);
        return download(bucket, key, temp);
    }

    @Override
    public File download(String bucket, String key, File destination) {
        try (S3Client s3 = client()) {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();
            byte[] bytes = s3.getObject(getRequest, ResponseTransformer.toBytes()).asByteArray();
            Files.write(destination.toPath(), bytes);
            return destination;
        } catch (Exception e) {
            log.error("Error al descargar {} desde bucket {}: {}", key, bucket, e.getMessage(), e);
            throw new IllegalStateException("No se pudo descargar el archivo desde S3", e);
        }
    }

    @Override
    public void upload(String bucket, String key, byte[] data) {
        try (S3Client s3 = client()) {
            ensureFolderStructure(s3, bucket, key);
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();
            s3.putObject(putRequest, RequestBody.fromBytes(data));
            log.info("Archivo subido a bucket={} key={}", bucket, key);
        } catch (Exception e) {
            log.error("Error subiendo {} a bucket {}: {}", key, bucket, e.getMessage(), e);
            throw new IllegalStateException("No se pudo subir el archivo a S3", e);
        }
    }

    @Override
    public String presign(String bucket, String key, int expirationHours) {
        try (S3Client s3 = client(); S3Presigner presigner = presigner()) {
            s3.headObject(HeadObjectRequest.builder().bucket(bucket).key(key).build());
            Duration expiry = Duration.ofHours(expirationHours <= 0 ? 1 : expirationHours);
            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(expiry)
                    .getObjectRequest(builder -> builder.bucket(bucket).key(key))
                    .build();
            PresignedGetObjectRequest presigned = presigner.presignGetObject(presignRequest);
            return presigned.url().toString();
        } catch (Exception e) {
            log.error("Error generando URL firmada para {}: {}", key, e.getMessage(), e);
            throw new IllegalStateException("No se pudo generar URL firmada", e);
        }
    }

    private File createTempFile(String key) {
        try {
            String suffix = key.contains(".") ? key.substring(key.lastIndexOf(".")) : ".tmp";
            return File.createTempFile("firma-", suffix);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo crear archivo temporal", e);
        }
    }

    private void ensureFolderStructure(S3Client s3Client, String bucketName, String s3Key) {
        try {
            String directory = s3Key.contains("/") ? s3Key.substring(0, s3Key.lastIndexOf("/")) : "";
            if (!directory.isEmpty()) {
                String folderKey = directory + "/";
                try {
                    s3Client.headObject(HeadObjectRequest.builder().bucket(bucketName).key(folderKey).build());
                } catch (Exception e) {
                    s3Client.putObject(
                            PutObjectRequest.builder().bucket(bucketName).key(folderKey).build(),
                            RequestBody.fromString(""));
                }
            }
        } catch (Exception e) {
            log.warn("No se pudo asegurar la carpeta en S3 para {}: {}", s3Key, e.getMessage());
        }
    }
}
