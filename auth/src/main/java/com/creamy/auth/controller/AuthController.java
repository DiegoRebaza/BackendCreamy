package com.creamy.auth.controller;

import com.creamy.auth.dto.UsuarioDTO;
import com.creamy.auth.model.User;
import com.creamy.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> request) {
        User user = userService.autenticar(request.get("email"), request.get("password"));

        Map<String, Object> resp = new HashMap<>();
        if (user == null) {
            // 401 para que el front no guarde una sesión sin token
            resp.put("error", "Correo o contraseña incorrectos");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(resp);
        }
        resp.put("status", "ok");
        resp.put("token", userService.generarToken(user));
        resp.put("usuario", UsuarioDTO.de(user));
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> request) {
        UsuarioDTO creado = userService.register(request);

        Map<String, Object> resp = new HashMap<>();
        resp.put("message", "Usuario creado exitosamente");
        resp.put("usuario", creado);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }
}
