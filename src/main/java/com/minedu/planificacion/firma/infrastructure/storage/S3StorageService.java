package com.minedu.planificacion.firma.infrastructure.storage;

import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.minedu.planificacion.firma.domain.ports.StoragePort;
import com.minedu.planificacion.firma.infrastructure.config.AppConfig;

import jakarta.annotation.PreDestroy;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.async.AsyncRequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.DownloadFileRequest;
import software.amazon.awssdk.transfer.s3.model.UploadRequest;

@Service
public class S3StorageService implements StoragePort {

    private static final Logger log = LoggerFactory.getLogger(S3StorageService.class);
    private final AppConfig appConfig;
    private final S3AsyncClient s3AsyncClient;
    private final S3TransferManager transferManager;

    public S3StorageService(AppConfig appConfig) {
        this.appConfig = appConfig;
        AppConfig.S3Config s3 = appConfig.getS3();
        AwsBasicCredentials credentials = AwsBasicCredentials.create(s3.getAccessKey(), s3.getSecretKey());
        S3Configuration serviceConfig = S3Configuration.builder()
                .pathStyleAccessEnabled(true)
                .chunkedEncodingEnabled(false)
                .build();
        this.s3AsyncClient = S3AsyncClient.builder()
                .endpointOverride(URI.create(s3.getEndpoint()))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .region(Region.of(s3.getRegion()))
                .serviceConfiguration(serviceConfig)
                .build();
        this.transferManager = S3TransferManager.builder()
                .s3Client(s3AsyncClient)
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
        try {
            Path path = destination.toPath();
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            DownloadFileRequest request = DownloadFileRequest.builder()
                    .getObjectRequest(GetObjectRequest.builder().bucket(bucket).key(key).build())
                    .destination(path)
                    .build();
            transferManager.downloadFile(request).completionFuture().join();
            return destination;
        } catch (Exception e) {
            log.error("Error al descargar {} desde bucket {}: {}", key, bucket, e.getMessage(), e);
            throw new IllegalStateException("No se pudo descargar el archivo desde S3", e);
        }
    }


    @Override
    public void upload(String bucket, String key, byte[] data) {
        try {
            UploadRequest upload = UploadRequest.builder()
                    .putObjectRequest(PutObjectRequest.builder().bucket(bucket).key(key).build())
                    .requestBody(AsyncRequestBody.fromBytes(data))
                    .build();
            transferManager.upload(upload).completionFuture().join();
            log.info("Archivo subido a bucket={} key={}", bucket, key);
        } catch (Exception e) {
            log.error("Error subiendo {} a bucket {}: {}", key, bucket, e.getMessage(), e);
            throw new IllegalStateException("No se pudo subir el archivo a S3", e);
        }
    }

    @Override
    public String presign(String bucket, String key, int expirationHours) {
        try (S3Presigner presigner = presigner()) {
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

    @PreDestroy
    public void close() {
        try {
            transferManager.close();
        } catch (Exception ignored) {
        }
        try {
            s3AsyncClient.close();
        } catch (Exception ignored) {
        }
    }
}
