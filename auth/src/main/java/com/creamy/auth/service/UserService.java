package com.creamy.auth.service;

import com.creamy.auth.model.User;
import com.creamy.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final HashService hashService;

    public Map<String, String> login(String email, String password) {
        if (email == null || password == null) return null;

        User user = userRepository.findByEmail(email.trim().toLowerCase());
        if (user == null) return null;

        String hashedInput = hashService.sha1(password);
        if (!hashedInput.equals(user.getPassword())) return null;

        String role = (user.getRole() != null && !user.getRole().isBlank()) ? user.getRole() : "USER";
        String token = jwtService.generateToken(user.getEmail(), role);

        Map<String, String> datos = new HashMap<>();
        datos.put("token", token);
        datos.put("role", role);
        return datos;
    }

    public String register(String email, String password) {
        String correoLimpio = email.trim().toLowerCase();
        User existing = userRepository.findByEmail(correoLimpio);
        if (existing != null) return "El usuario ya existe";

        User user = new User();
        user.setEmail(correoLimpio);
        user.setPassword(hashService.sha1(password));
        user.setRole("USER");
        userRepository.save(user);

        return "Usuario creado exitosamente";
    }
}