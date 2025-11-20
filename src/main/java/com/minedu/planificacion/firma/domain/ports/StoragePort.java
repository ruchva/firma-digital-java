package com.minedu.planificacion.firma.domain.ports;

import java.io.File;

public interface StoragePort {
    File download(String bucket, String key);
    File download(String bucket, String key, File destination);
    void upload(String bucket, String key, byte[] data);
    String presign(String bucket, String key, int expirationHours);
}
