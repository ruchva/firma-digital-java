package com.minedu.planificacion.firma.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoFirmaDto {
    private String jobId;
    private String status;
    private String message;
    private String signedPdfPath;
    private String signedPdfUrl;
}
