package com.minedu.planificacion.firma.domain.ports;

import com.minedu.planificacion.firma.domain.models.CertificadoActivo;
import com.minedu.planificacion.firma.domain.models.FirmaPayload;

public interface SignerPort {
    byte[] firmar(FirmaPayload payload, CertificadoActivo certificado);
}
