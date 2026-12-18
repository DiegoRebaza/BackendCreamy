package com.creamy.auth.service;

import com.creamy.auth.dto.UsuarioDTO;
import com.creamy.auth.model.User;
import com.creamy.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final HashService hashService;

    /** Devuelve el usuario si las credenciales son correctas, o null si no. */
    public User autenticar(String email, String password) {
        if (email == null || password == null) return null;
        User user = userRepository.findByEmail(email.trim().toLowerCase());
        if (user == null) return null;

        String hashedInput = hashService.sha1(password);
        return hashedInput.equals(user.getPassword()) ? user : null;
    }

    public String generarToken(User user) {
        return jwtService.generateToken(user.getEmail(), user.getRole());
    }

    public String getRole(String email) {
        User user = userRepository.findByEmail(email);
        return user != null ? user.getRole() : null;
    }

    /** Registro público: siempre crea usuarios con rol USER. */
    public UsuarioDTO register(Map<String, String> datos) {
        return crear(datos, false);
    }

    // --- Administración de usuarios ---

    public List<UsuarioDTO> listar() {
        return userRepository.findAll().stream().map(UsuarioDTO::de).toList();
    }

    /** Creación desde el panel de admin: permite elegir el rol. */
    public UsuarioDTO crearDesdeAdmin(Map<String, String> datos) {
        return crear(datos, true);
    }

    public UsuarioDTO actualizar(Long id, Map<String, String> datos) {
        User user = buscar(id);

        if (datos.containsKey("email")) {
            String email = normalizarEmail(datos.get("email"));
            User otro = userRepository.findByEmail(email);
            if (otro != null && !otro.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese correo");
            }
            user.setEmail(email);
        }
        String password = datos.get("password");
        if (password != null && !password.isBlank()) {
            validarPassword(password);
            user.setPassword(hashService.sha1(password));
        }
        if (datos.containsKey("role")) {
            user.setRole(normalizarRol(datos.get("role")));
        }
        aplicarPerfil(user, datos);
        return UsuarioDTO.de(userRepository.save(user));
    }

    public void eliminar(Long id, String emailSolicitante) {
        User user = buscar(id);
        if (user.getEmail().equalsIgnoreCase(emailSolicitante)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes eliminar tu propia cuenta");
        }
        userRepository.delete(user);
    }

    // --- Auxiliares ---

    private UsuarioDTO crear(Map<String, String> datos, boolean permitirRol) {
        String email = normalizarEmail(datos.get("email"));
        if (userRepository.findByEmail(email) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario ya existe");
        }
        String password = datos.get("password");
        validarPassword(password);

        User user = new User();
        user.setEmail(email);
        user.setPassword(hashService.sha1(password));
        user.setRole(permitirRol ? normalizarRol(datos.get("role")) : "USER");
        aplicarPerfil(user, datos);
        return UsuarioDTO.de(userRepository.save(user));
    }

    /** Solo atendemos la Región Metropolitana. */
    private static final java.util.Set<String> COMUNAS_RM = java.util.Set.of(
            "Cerrillos", "Cerro Navia", "Conchalí", "El Bosque", "Estación Central",
            "Huechuraba", "Independencia", "La Cisterna", "La Florida", "La Granja",
            "La Pintana", "La Reina", "Las Condes", "Lo Barnechea", "Lo Espejo",
            "Lo Prado", "Macul", "Maipú", "Ñuñoa", "Pedro Aguirre Cerda",
            "Peñalolén", "Providencia", "Pudahuel", "Quilicura", "Quinta Normal",
            "Recoleta", "Renca", "San Joaquín", "San Miguel", "San Ramón",
            "Santiago", "Vitacura", "Puente Alto", "Pirque", "San José de Maipo",
            "Colina", "Lampa", "Til Til", "San Bernardo", "Buin",
            "Calera de Tango", "Paine", "Melipilla", "Alhué", "Curacaví",
            "María Pinto", "San Pedro", "Talagante", "El Monte", "Isla de Maipo",
            "Padre Hurtado", "Peñaflor");

    private void aplicarPerfil(User user, Map<String, String> datos) {
        if (datos.containsKey("nombre")) user.setNombre(limpiar(datos.get("nombre"), 50));
        if (datos.containsKey("apellidos")) user.setApellidos(limpiar(datos.get("apellidos"), 100));
        if (datos.containsKey("run")) user.setRun(limpiar(datos.get("run"), 9));
        if (datos.containsKey("comuna")) {
            String comuna = limpiar(datos.get("comuna"), 100);
            if (comuna != null && !COMUNAS_RM.contains(comuna)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La comuna debe ser de la Región Metropolitana");
            }
            user.setComuna(comuna);
        }
        if (datos.containsKey("direccion")) user.setDireccion(limpiar(datos.get("direccion"), 300));
    }

    private User buscar(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado con id: " + id));
    }

    private String normalizarEmail(String email) {
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa un correo válido");
        }
        return email.trim().toLowerCase();
    }

    private void validarPassword(String password) {
        if (password == null || password.length() < 4 || password.length() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 4 caracteres");
        }
    }

    private String normalizarRol(String rol) {
        return "admin".equalsIgnoreCase(rol) ? "ADMIN" : "USER";
    }

    private String limpiar(String valor, int max) {
        if (valor == null) return null;
        String v = valor.trim();
        if (v.isEmpty()) return null;
        return v.length() > max ? v.substring(0, max) : v;
    }
}
