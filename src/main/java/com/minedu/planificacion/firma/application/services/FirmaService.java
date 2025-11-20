package com.minedu.planificacion.firma.application.services;

import com.minedu.planificacion.firma.application.dto.FirmaLoteRequest;
import com.minedu.planificacion.firma.application.dto.FirmaResultDto;
import com.minedu.planificacion.firma.application.dto.ResultadoFirmaDto;
import com.minedu.planificacion.firma.application.dto.SolicitudFirmaRequest;
import com.minedu.planificacion.firma.application.dto.SolicitudFirmaUrlRequest;

public interface FirmaService {
    ResultadoFirmaDto firmarSync(SolicitudFirmaRequest request);
    ResultadoFirmaDto firmarDesdeUrl(SolicitudFirmaUrlRequest request);
    void firmarLoteAsync(FirmaLoteRequest request);
}
