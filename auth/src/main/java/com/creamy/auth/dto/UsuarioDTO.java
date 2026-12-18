package com.creamy.auth.dto;

import com.creamy.auth.model.User;

// Lo que se devuelve al front: nunca incluye la contraseña
public record UsuarioDTO(
        Long id,
        String email,
        String role,
        String nombre,
        String apellidos,
        String run,
        String comuna,
        String direccion
) {
    public static UsuarioDTO de(User u) {
        return new UsuarioDTO(
                u.getId(),
                u.getEmail(),
                u.getRole() == null ? null : u.getRole().toLowerCase(),
                u.getNombre(),
                u.getApellidos(),
                u.getRun(),
                u.getComuna(),
                u.getDireccion()
        );
    }
}
