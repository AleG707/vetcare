package com.vetcare.web.config;

import com.vetcare.common.dto.ErrorRespuesta;
import lombok.Getter;

import java.util.List;

@Getter
public class ApiException extends RuntimeException {

    private final int estadoHttp;
    private final String codigo;
    private final List<String> detalles;

    public ApiException(int estadoHttp, String codigo, String mensaje, List<String> detalles) {
        super(mensaje);
        this.estadoHttp = estadoHttp;
        this.codigo = codigo;
        this.detalles = detalles != null ? detalles : List.of();
    }

    public static ApiException fromErrorRespuesta(ErrorRespuesta error) {
        List<String> det = error.campos() != null
                ? error.campos().entrySet().stream().map(e -> e.getKey() + ": " + e.getValue()).toList()
                : List.of();
        return new ApiException(
                error.status(),
                error.error(),
                error.mensaje(),
                det
        );
    }
}
