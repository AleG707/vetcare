package com.vetcare.web.config;

import com.vetcare.common.security.Rol;

import java.io.Serializable;

public record UsuarioSesion(
        String token,
        String usuarioId,
        String nombre,
        String correo,
        Rol rol,
        String propietarioId,
        String proveedorId
) implements Serializable {
    public static final String SESSION_ATTR = "VETCARE_USUARIO_SESION";
}

