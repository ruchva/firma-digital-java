package com.minedu.planificacion.firma.presentation.controllers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.util.StringUtils;

import com.minedu.planificacion.firma.application.dto.FirmaLoteRequest;
import com.minedu.planificacion.firma.application.services.FirmaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/firmas")
@Validated
@RequiredArgsConstructor
public class FirmaLoteController {

    private static final Logger log = LoggerFactory.getLogger(FirmaLoteController.class);
    private final FirmaService firmaService;

    @PostMapping("/firmar-lote")
    public ResponseEntity<Map<String, Object>> firmarLote(@RequestBody @Valid FirmaLoteRequest request) {
        try {
            String jobId = StringUtils.hasText(request.getJobId()) ? request.getJobId() : UUID.randomUUID().toString();
            request.setJobId(jobId);

            firmaService.firmarLoteAsync(request);

            Map<String, Object> body = new HashMap<>();
            body.put("status", "accepted");
            body.put("message", "Se recibieron " + request.getDiplomas().size() + " documentos para firma digital");
            body.put("total", request.getDiplomas().size());
            body.put("jobId", jobId);

            return ResponseEntity.ok(body);
        } catch (Exception e) {
            log.error("Error al enviar a firma por lote (jobId={}): {}", request.getJobId(), e.getMessage(), e);
            Map<String, Object> body = new HashMap<>();
            body.put("status", "error");
            body.put("message", "No se pudo procesar la solicitud de firma en lote");
            body.put("detalleError", e.getMessage());
            return ResponseEntity.internalServerError().body(body);
        }
    }
}
