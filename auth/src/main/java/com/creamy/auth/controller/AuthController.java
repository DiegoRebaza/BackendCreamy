package com.creamy.auth.controller;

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
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");
        Map<String, String> authData = userService.login(email, password);

        Map<String, String> resp = new HashMap<>();
        if (authData == null) {
            resp.put("status", "error");
            resp.put("message", "Correo o contraseña incorrectos");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(resp);
        }

        resp.put("status", "ok");
        resp.put("token", authData.get("token"));
        resp.put("role", authData.get("role"));
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");
        String resultado = userService.register(email, password);

        Map<String, String> resp = new HashMap<>();
        resp.put("message", resultado);

        if ("El usuario ya existe".equals(resultado)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(resp);
        }
        return ResponseEntity.ok(resp);
    }
}