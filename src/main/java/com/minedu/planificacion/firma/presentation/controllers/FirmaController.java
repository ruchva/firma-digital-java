package com.minedu.planificacion.firma.presentation.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.minedu.planificacion.firma.application.dto.ResultadoFirmaDto;
import com.minedu.planificacion.firma.application.dto.SolicitudFirmaRequest;
import com.minedu.planificacion.firma.application.dto.SolicitudFirmaUrlRequest;
import com.minedu.planificacion.firma.application.services.FirmaService;
import com.minedu.planificacion.firma.domain.models.ResponseModel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/firmas")
@Validated
@RequiredArgsConstructor
public class FirmaController {

    private static final Logger log = LoggerFactory.getLogger(FirmaController.class);
    private final FirmaService firmaService;

    @PostMapping("/firmar")
    public ResponseEntity<ResponseModel<ResultadoFirmaDto>> firmar(@RequestBody @Validated SolicitudFirmaRequest request) {
        try {
            ResultadoFirmaDto result = firmaService.firmarSync(request);
            return ResponseEntity.ok(ResponseModel.exito("Documento firmado", result));
        } catch (Exception e) {
            log.error("Error firmando (uuid={}): {}", request.getUuidTrack(), e.getMessage(), e);
            ResponseModel<ResultadoFirmaDto> error = ResponseModel.error("No se pudo firmar el documento", 500, e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    @PostMapping("/firmar-url")
    public ResponseEntity<ResponseModel<ResultadoFirmaDto>> firmarUrl(@RequestBody @Validated SolicitudFirmaUrlRequest request) {
        try {
            ResultadoFirmaDto result = firmaService.firmarDesdeUrl(request);
            return ResponseEntity.ok(ResponseModel.exito("Documento firmado", result));
        } catch (Exception e) {
            log.error("Error firmando desde URL (uuid={}): {}", request.getUuidTrack(), e.getMessage(), e);
            ResponseModel<ResultadoFirmaDto> error = ResponseModel.error("No se pudo firmar el documento", 500, e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }
}
