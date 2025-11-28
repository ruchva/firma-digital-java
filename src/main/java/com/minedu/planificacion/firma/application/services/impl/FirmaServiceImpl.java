package com.minedu.planificacion.firma.application.services.impl;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minedu.planificacion.firma.application.dto.DiplomaLoteRequest;
import com.minedu.planificacion.firma.application.dto.DiplomaSignedDto;
import com.minedu.planificacion.firma.application.dto.FirmaLoteRequest;
import com.minedu.planificacion.firma.application.dto.FirmaResultDto;
import com.minedu.planificacion.firma.application.dto.ResultadoFirmaDto;
import com.minedu.planificacion.firma.application.dto.SolicitudFirmaRequest;
import com.minedu.planificacion.firma.application.dto.SolicitudFirmaUrlRequest;
import com.minedu.planificacion.firma.application.services.FirmaService;
import com.minedu.planificacion.firma.application.services.SoftokenService;
import com.minedu.planificacion.firma.domain.models.CertificadoActivo;
import com.minedu.planificacion.firma.domain.models.FirmaPayload;
import com.minedu.planificacion.firma.domain.ports.JobQueuePort;
import com.minedu.planificacion.firma.domain.ports.SignerPort;
import com.minedu.planificacion.firma.domain.ports.StoragePort;
import com.minedu.planificacion.firma.infrastructure.config.AppConfig;

@Service
public class FirmaServiceImpl implements FirmaService {

    private static final Logger log = LoggerFactory.getLogger(FirmaServiceImpl.class);
    private final java.util.concurrent.Executor firmaExecutor;
    private final StoragePort storage;
    private final SoftokenService softokenService;
    private final SignerPort signer;
    private final JobQueuePort jobQueue;
    private final AppConfig appConfig;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${app.s3.bucket-name:diplomas}")
    private String defaultBucket;

    public FirmaServiceImpl(StoragePort storage, SoftokenService softokenService, SignerPort signer,
            JobQueuePort jobQueue, AppConfig appConfig, ObjectMapper objectMapper,
            @Qualifier("firmaLoteExecutor") java.util.concurrent.Executor firmaExecutor) {
        this.storage = storage;
        this.softokenService = softokenService;
        this.signer = signer;
        this.jobQueue = jobQueue;
        this.appConfig = appConfig;
        this.objectMapper = objectMapper;
        this.firmaExecutor = firmaExecutor;
    }

    @Override
    public ResultadoFirmaDto firmarSync(SolicitudFirmaRequest request) {
        validateFields(request.getPdfPath(), request.getPin());

        CertificadoActivo cert = softokenService.resolverCertificado(request.getUsername(), request.getPin());
        File temp = storage.download(defaultBucket, request.getPdfPath());

        byte[] firmado = signer.firmar(
                new FirmaPayload(request.getUuidTrack(), readBytes(temp), request.getPin()),
                cert);

        String destino = destinoFirmado(request.getPdfPath());
        storage.upload(defaultBucket, destino, firmado);
        String url = storage.presign(defaultBucket, destino, 4);

        return ResultadoFirmaDto.builder()
                .jobId(request.getUuidTrack())
                .status("success")
                .message("Documento firmado")
                .signedPdfPath(destino)
                .signedPdfUrl(url)
                .build();
    }

    @Override
    public ResultadoFirmaDto firmarDesdeUrl(SolicitudFirmaUrlRequest request) {
        validateFields(request.getUrlArchivo(), request.getPin());
        CertificadoActivo cert = softokenService.resolverCertificado(request.getUsername(), request.getPin());

        byte[] pdf = descargarPdf(request.getUrlArchivo());

        byte[] firmado = signer.firmar(
                new FirmaPayload(request.getUuidTrack(), pdf, request.getPin()),
                cert);

        String destino = destinoFirmado(request.getNombreArchivo());
        storage.upload(defaultBucket, destino, firmado);
        String url = storage.presign(defaultBucket, destino, 4);

        return ResultadoFirmaDto.builder()
                .jobId(request.getUuidTrack())
                .status("success")
                .message("Documento firmado")
                .signedPdfPath(destino)
                .signedPdfUrl(url)
                .build();
    }

    @Override
    @Async
    public void firmarLoteAsync(FirmaLoteRequest request) {
        FirmaResultDto resultado = null;
        String jobId = StringUtils.hasText(request.getJobId()) ? request.getJobId()
                : jobQueue.enqueue("firma-lote", request);
        request.setJobId(jobId);

        try {
            List<DiplomaSignedDto> firmados = Collections.synchronizedList(new ArrayList<>());
            List<String> errores = Collections.synchronizedList(new ArrayList<>());

            CertificadoActivo cert = softokenService.resolverCertificado(request.getUsername(), request.getPin());

            List<CompletableFuture<Void>> futures = request.getDiplomas().stream()
                    .map(item -> CompletableFuture.runAsync(() -> {
                        try {
                            procesarFirmaLote(item, request, cert, firmados);
                        } catch (Exception e) {
                            log.error("Error firmando {}: {}", item.getDiplomaGenerado(), e.getMessage(), e);
                            errores.add(item.getDiplomaGenerado() + ": " + e.getMessage());
                        }
                    }, firmaExecutor))
                    .collect(Collectors.toList());

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

            String status = errores.isEmpty() ? "COMPLETED" : (firmados.isEmpty() ? "FAILED" : "PARTIAL");
            resultado = construirResultado(jobId, request.getUsername(), firmados, errores, status);

            log.info("Lote {} procesado status={} firmados={} errores={}", jobId, status, firmados.size(),
                    errores.size());
        } catch (Exception e) {
            log.error("Error general al procesar lote {}: {}", jobId, e.getMessage(), e);
            resultado = construirResultado(jobId, request.getUsername(), new ArrayList<>(),
                    List.of(e.getMessage()), "FAILED");
        } finally {
            if (resultado != null) {
                enviarResultadoBackend(resultado);
            }
        }
    }

    private void procesarFirmaLote(DiplomaLoteRequest item, FirmaLoteRequest request,
            CertificadoActivo cert, List<DiplomaSignedDto> firmados) {
        File temp = storage.download(defaultBucket, item.getDiplomaGenerado());
        byte[] firmado = signer.firmar(
                new FirmaPayload(item.getDiplomaGenerado(), readBytes(temp), request.getPin()),
                cert);

        String destino = destinoFirmado(item.getDiplomaGenerado());
        storage.upload(defaultBucket, destino, firmado);

        firmados.add(DiplomaSignedDto.builder()
                .diplomaGenerado(item.getDiplomaGenerado())
                .diplomaFirmado(destino)
                .idLote(item.getIdLote())
                .codigoRude(item.getCodigoRude())
                .build());
    }

    private FirmaResultDto construirResultado(String jobId, String usuario, List<DiplomaSignedDto> firmados,
            List<String> errores, String status) {
        return FirmaResultDto.builder()
                .jobId(jobId)
                .status(status)
                .diplomas(firmados)
                .errorMessage(errores.isEmpty() ? null : String.join("; ", errores))
                .usuarioFirma(usuario)
                .cantidadFirmados(firmados.size())
                .build();
    }

    private String destinoFirmado(String originalKey) {
        String clean = originalKey;
        if (originalKey.contains("/")) {
            int idx = originalKey.lastIndexOf('/');
            String name = originalKey.substring(idx + 1);
            String path = originalKey.substring(0, idx + 1);
            return path + "firmado_" + name;
        }
        return "firmado_" + clean;
    }

    private byte[] readBytes(File file) {
        try {
            return Files.readAllBytes(file.toPath());
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer el archivo temporal", e);
        }
    }

    private byte[] descargarPdf(String url) {
        try {
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(60))
                    .GET()
                    .build();
            HttpResponse<byte[]> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("HTTP " + response.statusCode() + " al descargar archivo");
            }
            return response.body();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo descargar el archivo desde la URL", e);
        }
    }

    private void enviarResultadoBackend(FirmaResultDto result) {
        String coreApi = appConfig.getBackend().getCoreApi();
        String apiToken = appConfig.getBackend().getApiToken();

        if (!StringUtils.hasText(coreApi) || !StringUtils.hasText(apiToken)) {
            log.warn("No se envió el resultado al backend-core porque coreApi/apiToken no están configurados");
            return;
        }

        long timeoutMs = appConfig.getBackend().getTimeoutMs();
        if (timeoutMs <= 0) {
            timeoutMs = 30000;
        }

        try {
            String body = objectMapper.writeValueAsString(result);
            String url = coreApi + "/worker/save-signature-result";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiToken)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("backend-core devolvió HTTP {} al guardar resultado de firma: {}", response.statusCode(),
                        response.body());
            } else {
                log.info("Resultado de firma enviado a backend-core (jobId={})", result.getJobId());
            }
        } catch (Exception e) {
            log.error("No se pudo enviar el resultado de firma al backend-core: {}", e.getMessage(), e);
        }
    }

    private void validateFields(String pathOrUrl, String pin) {
        if (!StringUtils.hasText(pathOrUrl)) {
            throw new IllegalArgumentException("Debe especificar el archivo a firmar");
        }
        if (!StringUtils.hasText(pin)) {
            throw new IllegalArgumentException("El PIN es obligatorio");
        }
    }

    public boolean downloadSoftkey(String username) {
        try {
            storage.download("tokens", username + ".p12", new File("tokens/" + username + ".p12"));
            return true;
        } catch (Exception e) {
            log.error("Error descargando softtoken para usuario {}: {}", username, e.getMessage(), e);
            return false;
        }
    }
}
