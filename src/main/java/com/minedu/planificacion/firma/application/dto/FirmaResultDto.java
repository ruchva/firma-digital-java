package com.minedu.planificacion.firma.application.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FirmaResultDto {
    private String jobId;
    private String status; // COMPLETED, PARTIAL, FAILED
    private List<DiplomaSignedDto> diplomas;
    private String errorMessage;
    private String usuarioFirma;
    private Integer cantidadFirmados;
}
