package com.creamy.compra.service;

import com.creamy.compra.client.ProductoClient;
import com.creamy.compra.exception.BadRequestException;
import com.creamy.compra.exception.ResourceNotFoundException;
import com.creamy.compra.model.Encargo;
import com.creamy.compra.model.Pedido;
import com.creamy.compra.repository.EncargoRepository;
import com.creamy.compra.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompraService {

    private final PedidoRepository pedidoRepository;
    private final EncargoRepository encargoRepository;
    private final ProductoClient productoClient;

    /** Comunas con despacho: solo Región Metropolitana. */
    public static final Set<String> COMUNAS_DESPACHO = Set.of(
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

    /** Estados en los que el pedido ya no tiene productos reservados. */
    private static boolean liberaStock(String estado) {
        return "Cancelado".equals(estado);
    }

    public static final Set<String> ESTADOS_PEDIDO = Set.of(
            "Confirmado", "En preparación", "Listo para retiro", "En camino", "Entregado", "Cancelado");

    // --- PEDIDOS ---
    @Transactional
    public Pedido registrarPedido(Pedido pedido) {
        if ("despacho".equalsIgnoreCase(pedido.getTipoEntrega()) && "efectivo".equalsIgnoreCase(pedido.getMetodoPago())) {
            throw new BadRequestException("El pago en efectivo solo está disponible para retiro en tienda.");
        }
        if ("despacho".equalsIgnoreCase(pedido.getTipoEntrega())
                && (pedido.getDireccion() == null || pedido.getDireccion().isBlank())) {
            throw new BadRequestException("La dirección es obligatoria para despacho.");
        }
        if ("despacho".equalsIgnoreCase(pedido.getTipoEntrega())
                && (pedido.getComuna() == null || !COMUNAS_DESPACHO.contains(pedido.getComuna().trim()))) {
            throw new BadRequestException("Solo hacemos despacho a comunas de la Región Metropolitana.");
        }
        if (pedido.getItems() == null || pedido.getItems().isEmpty()) {
            throw new BadRequestException("El pedido debe tener al menos un producto.");
        }

        pedido.setId(null);
        pedido.setNumero("CRM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        pedido.setUsuarioEmail(pedido.getUsuarioEmail().trim().toLowerCase());
        if (pedido.getEstado() == null || !ESTADOS_PEDIDO.contains(pedido.getEstado())) {
            pedido.setEstado("Confirmado");
        }
        pedido.setFecha(java.time.LocalDateTime.now());

        // El total se calcula en el servidor, no se confía en lo que manda el navegador
        int subtotal = 0;
        for (var item : pedido.getItems()) {
            item.setId(null);
            item.setPedido(pedido);
            // Las fotos subidas (data URL) no caben en la columna de imagen del item
            if (item.getImagen() != null && item.getImagen().length() > 255) {
                item.setImagen(null);
            }
            subtotal += item.getPrecio() * item.getCantidad();
        }
        int envio = pedido.getEnvio() == null ? 0 : pedido.getEnvio();
        pedido.setSubtotal(subtotal);
        pedido.setEnvio(envio);
        pedido.setTotal(subtotal + envio);

        // Reserva el stock antes de guardar; si algo falla después, se devuelve
        boolean reservado = !liberaStock(pedido.getEstado());
        if (reservado) productoClient.descontar(pedido.getItems());
        try {
            return pedidoRepository.save(pedido);
        } catch (RuntimeException e) {
            if (reservado) productoClient.reponer(pedido.getItems());
            throw e;
        }
    }

    @Transactional
    public Pedido actualizarPedido(Long id, Map<String, Object> campos) {
        Pedido pedido = obtenerPedidoPorId(id);
        if (campos.containsKey("estado")) {
            String estado = String.valueOf(campos.get("estado"));
            if (!ESTADOS_PEDIDO.contains(estado)) {
                throw new BadRequestException("Estado no válido. Usa uno de: " + String.join(", ", ESTADOS_PEDIDO));
            }
            String anterior = pedido.getEstado();
            if (!liberaStock(anterior) && liberaStock(estado)) {
                productoClient.reponer(pedido.getItems());
            } else if (liberaStock(anterior) && !liberaStock(estado)) {
                productoClient.descontar(pedido.getItems());
            }
            pedido.setEstado(estado);
        }
        return pedidoRepository.save(pedido);
    }

    @Transactional
    public void eliminarPedido(Long id) {
        Pedido pedido = obtenerPedidoPorId(id);
        // Un pedido que nunca se entregó devuelve sus productos al stock
        if (!liberaStock(pedido.getEstado()) && !"Entregado".equals(pedido.getEstado())) {
            productoClient.reponer(pedido.getItems());
        }
        pedidoRepository.delete(pedido);
    }

    public List<Pedido> listarTodosLosPedidos() {
        return pedidoRepository.findAllByOrderByFechaDesc();
    }

    public Pedido obtenerPedidoPorId(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado con id: " + id));
    }

    public List<Pedido> listarPedidosPorUsuario(String email) {
        return pedidoRepository.findByUsuarioEmailIgnoreCaseOrderByFechaDesc(email);
    }

    // --- ENCARGOS ---
    public static final List<String> ESTADOS_ENCARGO = List.of(
            "Pendiente", "Confirmado", "En preparación", "Listo para retiro", "Entregado", "Cancelado");

    @Transactional
    public Encargo crearEncargo(Encargo encargo) {
        encargo.setId(null);
        encargo.setEstado("Pendiente");
        encargo.setCreado(java.time.LocalDateTime.now());
        if (encargo.getCorreo() != null) {
            String correo = encargo.getCorreo().trim().toLowerCase();
            encargo.setCorreo(correo.isEmpty() ? null : correo);
        }
        return encargoRepository.save(encargo);
    }

    @Transactional
    public Encargo actualizarEncargo(Long id, Map<String, Object> campos) {
        Encargo encargo = obtenerEncargoPorId(id);
        if (campos.containsKey("estado")) {
            String estado = String.valueOf(campos.get("estado"));
            if (!ESTADOS_ENCARGO.contains(estado)) {
                throw new BadRequestException("Estado no válido. Usa uno de: " + String.join(", ", ESTADOS_ENCARGO));
            }
            encargo.setEstado(estado);
        }
        return encargoRepository.save(encargo);
    }

    @Transactional
    public void eliminarEncargo(Long id) {
        encargoRepository.delete(obtenerEncargoPorId(id));
    }

    public List<Encargo> listarEncargosPorUsuario(String email) {
        return encargoRepository.findByCorreoIgnoreCaseOrderByCreadoDesc(email);
    }

    public List<Encargo> listarTodosLosEncargos() {
        return encargoRepository.findAllByOrderByCreadoDesc();
    }

    public Encargo obtenerEncargoPorId(Long id) {
        return encargoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Encargo no encontrado con id: " + id));
    }
}