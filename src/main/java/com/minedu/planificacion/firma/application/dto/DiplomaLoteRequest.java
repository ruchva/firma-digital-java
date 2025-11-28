package com.minedu.planificacion.firma.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DiplomaLoteRequest {
    @NotBlank(message = "diplomaGenerado es obligatorio")
    private String diplomaGenerado;

    @NotNull(message = "idLote es obligatorio")
    private Long idLote;

    private String codigoRude;
}
