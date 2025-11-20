package com.minedu.planificacion.firma.domain.models;

public record FirmaPayload(String referencia, byte[] pdfBytes, String pin) {
}
