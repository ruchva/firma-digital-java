package com.minedu.planificacion.firma.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SolicitudFirmaUrlRequest {
    @NotBlank(message = "uuidTrack es obligatorio")
    private String uuidTrack;

    @NotBlank(message = "urlArchivo es obligatorio")
    private String urlArchivo;

    @NotBlank(message = "nombreArchivo es obligatorio")
    private String nombreArchivo;

    @NotNull(message = "usuarioId es obligatorio")
    private Integer usuarioId;

    @NotBlank(message = "pin es obligatorio")
    private String pin;

    private String callbackUrl;
}
