package com.minedu.planificacion.firma.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiplomaSignedDto {
    private String diplomaGenerado;
    private String diplomaFirmado;
    private Long idLote;
    private String codigoRude;
}
