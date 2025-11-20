package com.minedu.planificacion.firma.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SolicitudFirmaRequest {
    @NotBlank(message = "uuidTrack es obligatorio")
    private String uuidTrack;

    @NotBlank(message = "pdfPath es obligatorio")
    private String pdfPath;

    @NotBlank(message = "nombreArchivo es obligatorio")
    private String nombreArchivo;

    @NotNull(message = "usuarioId es obligatorio")
    private Integer usuarioId;

    @NotBlank(message = "pin es obligatorio")
    private String pin;

    private String callbackUrl;
}
