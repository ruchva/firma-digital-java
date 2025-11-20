package com.minedu.planificacion.firma.domain.models;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

@Getter
@Builder
@ToString
public class ResponseModel<T> {
    private final boolean exitoso;
    private final String mensaje;
    private final T datos;
    private final Integer estado;
    private final String detalleError;

    public static <T> ResponseModel<T> exito(String mensaje, T datos) {
        return ResponseModel.<T>builder()
                .exitoso(true)
                .mensaje(mensaje)
                .datos(datos)
                .estado(200)
                .build();
    }

    public static <T> ResponseModel<T> exito(String mensaje) {
        return ResponseModel.<T>builder()
                .exitoso(true)
                .mensaje(mensaje)
                .estado(200)
                .build();
    }

    public static <T> ResponseModel<T> error(String mensaje, int estado, String detalleError) {
        return ResponseModel.<T>builder()
                .exitoso(false)
                .mensaje(mensaje)
                .estado(estado)
                .detalleError(detalleError)
                .build();
    }

    public static <T> ResponseModel<T> error(String mensaje, int estado) {
        return ResponseModel.<T>builder()
                .exitoso(false)
                .mensaje(mensaje)
                .estado(estado)
                .build();
    }
}
