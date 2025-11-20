package com.minedu.planificacion.firma.infrastructure.jacobitus;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.security.KeyStore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.minedu.planificacion.firma.domain.models.CertificadoActivo;
import com.minedu.planificacion.firma.domain.models.FirmaPayload;
import com.minedu.planificacion.firma.domain.ports.SignerPort;
import com.minedu.planificacion.firma.domain.ports.StoragePort;

import bo.firmadigital.jacobitus.firmador.FirmadorPdf;
import bo.firmadigital.jacobitus.firmador.Opciones;

@Component
public class JacobitusSignerAdapter implements SignerPort {

    private static final Logger log = LoggerFactory.getLogger(JacobitusSignerAdapter.class);
    private final StoragePort storagePort;

    public JacobitusSignerAdapter(StoragePort storagePort) {
        this.storagePort = storagePort;
    }

    @Override
    public byte[] firmar(FirmaPayload payload, CertificadoActivo cert) {
        File pkcs12 = null;
        boolean downloaded = false;
        try {
            Opciones opciones = new Opciones();
            //long slot = cert.getTipo() == CertificadoActivo.Tipo.PKCS11 ? cert.getSlot() : -1L;
            long slot = -1L;
            String alias = cert.getAlias();

            if (cert.getTipo() == CertificadoActivo.Tipo.PKCS11) {
                configurarPkcs11(opciones, cert);
                alias = aliasValido(alias);
            } else {
                pkcs12 = resolverPkcs12(cert);
                downloaded = cert.getBucketName() != null;
                opciones.setToken(pkcs12);
                alias = aliasPkcs12(pkcs12, payload.pin(), alias);
            }

            try (ByteArrayInputStream in = new ByteArrayInputStream(payload.pdfBytes());
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {

                FirmadorPdf firmador = FirmadorPdf.getInstance(slot, alias, payload.pin(), opciones);
                firmador.firmar(in, out);

                byte[] firmado = out.toByteArray();
                log.info("Documento {} firmado correctamente", payload.referencia());
                return firmado;
            }
        } catch (Exception e) {
            log.error("Error firmando documento {}: {}", payload.referencia(), e.getMessage(), e);
            throw new IllegalStateException("No se pudo firmar el documento", e);
        } finally {
            if (downloaded && pkcs12 != null && pkcs12.exists() && !pkcs12.delete()) {
                log.warn("No se pudo eliminar archivo temporal {}", pkcs12.getAbsolutePath());
            }
        }
    }

    private void configurarPkcs11(Opciones opciones, CertificadoActivo cert) {
        if (!StringUtils.hasText(cert.getProviderPath())) {
            throw new IllegalStateException("Ruta del proveedor PKCS11 no configurada");
        }
        opciones.setControlador(new File(cert.getProviderPath()));
    }

    private File resolverPkcs12(CertificadoActivo cert) {
        if (StringUtils.hasText(cert.getBucketName())) {
            return storagePort.download(cert.getBucketName(), cert.getRutaRemota());
        }
        if (StringUtils.hasText(cert.getRutaRemota())) {
            File local = new File(cert.getRutaRemota());
            if (!local.exists()) {
                throw new IllegalStateException("No se encontró el archivo PKCS12 en " + local.getAbsolutePath());
            }
            return local;
        }
        throw new IllegalStateException("No se especificó la ubicación del softoken PKCS12");
    }

    private String aliasPkcs12(File p12, String pin, String alias) {
        if (StringUtils.hasText(alias)) {
            return alias;
        }
        try {
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            try (InputStream in = Files.newInputStream(p12.toPath())) {
                keyStore.load(in, pin.toCharArray());
            }
            if (keyStore.aliases().hasMoreElements()) {
                return keyStore.aliases().nextElement();
            }
            throw new IllegalStateException("El archivo PKCS12 no contiene alias");
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo obtener el alias del PKCS12", e);
        }
    }

    private String aliasValido(String alias) {
        return StringUtils.hasText(alias) ? alias : "Certificado";
    }
}
