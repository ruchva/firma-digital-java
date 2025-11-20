package com.minedu.planificacion.firma.application.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

@Data
public class FirmaLoteRequest {
    private String jobId;

    @NotBlank(message = "username es obligatorio")
    private String username;

    @NotBlank(message = "pin es obligatorio")
    private String pin;

    @NotEmpty(message = "diplomas es obligatorio")
    @Valid
    private List<DiplomaLoteRequest> diplomas;
}
