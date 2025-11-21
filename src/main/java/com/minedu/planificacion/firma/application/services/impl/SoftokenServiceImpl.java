package com.minedu.planificacion.firma.application.services.impl;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.minedu.planificacion.firma.application.services.SoftokenService;
import com.minedu.planificacion.firma.domain.models.CertificadoActivo;
import com.minedu.planificacion.firma.infrastructure.config.AppConfig;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SoftokenServiceImpl implements SoftokenService {

    private final AppConfig appConfig;

    @Override
    public CertificadoActivo resolverCertificado(String usuarioId, String pin) {
        AppConfig.JacobitusConfig jacobitus = appConfig.getJacobitus();
        jacobitus.setTokenDirectory("tokens");
        jacobitus.setSoftoken(usuarioId + ".p12");
        String alias = jacobitus.getAlias();

        if (softokenLocalConfigurado(jacobitus)) {
            Path ruta = Path.of(jacobitus.getTokenDirectory(), nombreSoftoken(jacobitus.getSoftoken()));
            if (!Files.exists(ruta)) {
                throw new IllegalStateException("No se encontró el softoken configurado en " + ruta.toAbsolutePath());
            }
            return CertificadoActivo.builder()
                    .alias(alias)
                    .providerName("PKCS12")
                    .slot(-1)
                    .tipo(CertificadoActivo.Tipo.PKCS12)
                    .rutaRemota(ruta.toString())
                    .build();
        }

        if (StringUtils.hasText(jacobitus.getSoftokenObject())) {
            String bucket = appConfig.getTokens().getBucket();
            return CertificadoActivo.builder()
                    .alias(alias)
                    .providerName("PKCS12")
                    .slot(-1)
                    .tipo(CertificadoActivo.Tipo.PKCS12)
                    .bucketName(bucket)
                    .rutaRemota(nombreSoftoken(jacobitus.getSoftokenObject()))
                    .build();
        }

        String providerPath = jacobitus.getProviderPath();
        return CertificadoActivo.builder()
                .alias(alias)
                .providerPath(providerPath)
                .providerName(providerPath != null ? providerPath : "PKCS11")
                .slot(0)
                .tipo(CertificadoActivo.Tipo.PKCS11)
                .build();
    }

    private boolean softokenLocalConfigurado(AppConfig.JacobitusConfig jacobitus) {
        return StringUtils.hasText(jacobitus.getTokenDirectory()) && StringUtils.hasText(jacobitus.getSoftoken());
    }

    private String nombreSoftoken(String nombre) {
        if (!StringUtils.hasText(nombre)) {
            return nombre;
        }
        return nombre.toLowerCase().endsWith(".p12") ? nombre : nombre + ".p12";
    }
}
