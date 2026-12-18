package com.creamy.compra.controller;

import com.creamy.compra.model.Encargo;
import com.creamy.compra.model.Pedido;
import com.creamy.compra.service.CompraService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.*;

@RestController
@RequestMapping("/compras")
@RequiredArgsConstructor
public class CompraController {

    private final CompraService compraService;

    private EntityModel<Pedido> toPedidoModel(Pedido p) {
        return EntityModel.of(p,
                linkTo(methodOn(CompraController.class).obtenerPedido(p.getId())).withSelfRel(),
                linkTo(methodOn(CompraController.class).listarPorUsuario(p.getUsuarioEmail())).withRel("mis-compras"),
                linkTo(methodOn(CompraController.class).listarTodos()).withRel("todos-los-pedidos")
        );
    }

    private EntityModel<Encargo> toEncargoModel(Encargo e) {
        return EntityModel.of(e,
                linkTo(methodOn(CompraController.class).obtenerEncargo(e.getId())).withSelfRel(),
                linkTo(methodOn(CompraController.class).listarEncargos()).withRel("todos-los-encargos")
        );
    }

    // --- PEDIDOS ---
    @PostMapping
    public EntityModel<Pedido> registrarPedido(
            @RequestHeader(value = "X-User-Email", required = false) String emailToken,
            @RequestHeader(value = "X-User-Role", required = false) String rol,
            @Valid @RequestBody Pedido pedido) {
        // Un cliente siempre compra a su nombre; el admin puede crear pedidos para cualquier usuario
        boolean esAdmin = rol != null && rol.equalsIgnoreCase("admin");
        if (!esAdmin && emailToken != null && !emailToken.isBlank()) {
            pedido.setUsuarioEmail(emailToken);
        }
        return toPedidoModel(compraService.registrarPedido(pedido));
    }

    @PatchMapping("/{id}")
    public EntityModel<Pedido> actualizarPedido(@PathVariable Long id, @RequestBody Map<String, Object> campos) {
        return toPedidoModel(compraService.actualizarPedido(id, campos));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarPedido(@PathVariable Long id) {
        compraService.eliminarPedido(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public CollectionModel<EntityModel<Pedido>> listarTodos() {
        List<EntityModel<Pedido>> lista = compraService.listarTodosLosPedidos().stream()
                .map(this::toPedidoModel)
                .toList();
        return CollectionModel.of(lista,
                linkTo(methodOn(CompraController.class).listarTodos()).withSelfRel());
    }

    @GetMapping("/{id}")
    public EntityModel<Pedido> obtenerPedido(@PathVariable Long id) {
        return toPedidoModel(compraService.obtenerPedidoPorId(id));
    }

    @GetMapping("/usuario/{email}")
    public CollectionModel<EntityModel<Pedido>> listarPorUsuario(@PathVariable String email) {
        List<EntityModel<Pedido>> lista = compraService.listarPedidosPorUsuario(email).stream()
                .map(this::toPedidoModel)
                .toList();
        return CollectionModel.of(lista,
                linkTo(methodOn(CompraController.class).listarPorUsuario(email)).withSelfRel());
    }

    // --- ENCARGOS ---
    @PostMapping("/encargos")
    public EntityModel<Encargo> crearEncargo(
            @RequestHeader(value = "X-User-Email", required = false) String emailToken,
            @RequestHeader(value = "X-User-Role", required = false) String rol,
            @Valid @RequestBody Encargo encargo) {
        // Igual que en los pedidos: el encargo de un cliente queda siempre a su nombre
        boolean esAdmin = rol != null && rol.equalsIgnoreCase("admin");
        if (!esAdmin && emailToken != null && !emailToken.isBlank()) {
            encargo.setCorreo(emailToken);
        }
        return toEncargoModel(compraService.crearEncargo(encargo));
    }

    @PatchMapping("/encargos/{id}")
    public EntityModel<Encargo> actualizarEncargo(@PathVariable Long id, @RequestBody Map<String, Object> campos) {
        return toEncargoModel(compraService.actualizarEncargo(id, campos));
    }

    @DeleteMapping("/encargos/{id}")
    public ResponseEntity<Void> eliminarEncargo(@PathVariable Long id) {
        compraService.eliminarEncargo(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/encargos/usuario/{email}")
    public CollectionModel<EntityModel<Encargo>> listarEncargosPorUsuario(@PathVariable String email) {
        List<EntityModel<Encargo>> lista = compraService.listarEncargosPorUsuario(email).stream()
                .map(this::toEncargoModel)
                .toList();
        return CollectionModel.of(lista,
                linkTo(methodOn(CompraController.class).listarEncargosPorUsuario(email)).withSelfRel());
    }

    @GetMapping("/encargos")
    public CollectionModel<EntityModel<Encargo>> listarEncargos() {
        List<EntityModel<Encargo>> lista = compraService.listarTodosLosEncargos().stream()
                .map(this::toEncargoModel)
                .toList();
        return CollectionModel.of(lista,
                linkTo(methodOn(CompraController.class).listarEncargos()).withSelfRel());
    }

    @GetMapping("/encargos/{id}")
    public EntityModel<Encargo> obtenerEncargo(@PathVariable Long id) {
        return toEncargoModel(compraService.obtenerEncargoPorId(id));
    }
}