package com.creamy.auth.controller;

import com.creamy.auth.dto.UsuarioDTO;
import com.creamy.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Administración de usuarios. El gateway ya exige rol admin para /auth/usuarios,
 * y aquí se vuelve a comprobar con la cabecera que el gateway reenvía.
 */
@RestController
@RequestMapping("/auth/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UserService userService;

    private void exigirAdmin(String rol) {
        if (rol == null || !rol.equalsIgnoreCase("admin")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acceso denegado: requiere rol admin");
        }
    }

    @GetMapping
    public List<UsuarioDTO> listar(@RequestHeader(value = "X-User-Role", required = false) String rol) {
        exigirAdmin(rol);
        return userService.listar();
    }

    @PostMapping
    public ResponseEntity<UsuarioDTO> crear(@RequestHeader(value = "X-User-Role", required = false) String rol,
                                            @RequestBody Map<String, String> datos) {
        exigirAdmin(rol);
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.crearDesdeAdmin(datos));
    }

    @PutMapping("/{id}")
    public UsuarioDTO actualizar(@RequestHeader(value = "X-User-Role", required = false) String rol,
                                 @PathVariable Long id,
                                 @RequestBody Map<String, String> datos) {
        exigirAdmin(rol);
        return userService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@RequestHeader(value = "X-User-Role", required = false) String rol,
                                         @RequestHeader(value = "X-User-Email", required = false) String email,
                                         @PathVariable Long id) {
        exigirAdmin(rol);
        userService.eliminar(id, email == null ? "" : email);
        return ResponseEntity.noContent().build();
    }
}
