package com.minedu.planificacion.firma.domain.models;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class CertificadoActivo {
    public enum Tipo { PKCS11, PKCS12 }

    Tipo tipo;
    String providerPath;
    int slot;
    String alias;
    String bucketName;
    String rutaRemota;
    String providerName;
}
