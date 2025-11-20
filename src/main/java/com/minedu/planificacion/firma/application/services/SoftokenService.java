package com.minedu.planificacion.firma.application.services;

import com.minedu.planificacion.firma.domain.models.CertificadoActivo;

public interface SoftokenService {
    CertificadoActivo resolverCertificado(Integer usuarioId, String pin);
}
