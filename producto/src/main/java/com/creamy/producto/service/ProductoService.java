package com.creamy.producto.service;

import com.creamy.producto.exception.BadRequestException;
import com.creamy.producto.exception.ResourceNotFoundException;
import com.creamy.producto.model.Producto;
import com.creamy.producto.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;

    public List<Producto> listarTodos() {
        return productoRepository.findAll();
    }

    public Producto obtenerPorId(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
    }

    public List<Producto> listarPorCategoria(String categoria) {
        return productoRepository.findByCategoria(categoria);
    }

    public Producto guardar(Producto producto) {
        if (producto.getPrecioOriginal() == null) {
            producto.setPrecioOriginal(producto.getPrecio());
        }
        if (producto.getDescuento() == null) {
            producto.setDescuento(0);
        }
        if (producto.getStock() == null) {
            producto.setStock(0);
        }
        int precioFinal = (int) Math.round(producto.getPrecioOriginal() * (1 - producto.getDescuento() / 100.0));
        producto.setPrecio(precioFinal);
        return productoRepository.save(producto);
    }

    public Producto actualizarParcial(Long id, Map<String, Object> campos) {
        Producto existente = obtenerPorId(id);

        if (campos.containsKey("nombre")) {
            String nombre = texto(campos.get("nombre"));
            if (nombre == null || nombre.length() < 3 || nombre.length() > 60) {
                throw new BadRequestException("El nombre debe tener entre 3 y 60 caracteres");
            }
            existente.setNombre(nombre);
        }
        if (campos.containsKey("descripcion")) {
            String descripcion = texto(campos.get("descripcion"));
            if (descripcion == null || descripcion.length() < 10) {
                throw new BadRequestException("La descripción debe tener al menos 10 caracteres");
            }
            existente.setDescripcion(descripcion);
        }
        if (campos.containsKey("detalle")) {
            existente.setDetalle(texto(campos.get("detalle")));
        }
        if (campos.containsKey("imagen")) {
            String imagen = texto(campos.get("imagen"));
            if (imagen == null) throw new BadRequestException("La imagen es obligatoria");
            existente.setImagen(imagen);
        }
        if (campos.containsKey("alt")) {
            existente.setAlt(texto(campos.get("alt")));
        }
        if (campos.containsKey("categoria")) {
            String categoria = texto(campos.get("categoria"));
            if (categoria == null) throw new BadRequestException("La categoría es obligatoria");
            existente.setCategoria(categoria);
        }
        if (campos.containsKey("tag")) {
            existente.setTag(texto(campos.get("tag")));
        }
        if (campos.containsKey("precio")) {
            int precio = entero(campos.get("precio"), "precio");
            if (precio < 1 || precio > 1_000_000) {
                throw new BadRequestException("El precio debe estar entre 1 y 1.000.000");
            }
            existente.setPrecioOriginal(precio);
        }
        if (campos.containsKey("descuento")) {
            int descuento = entero(campos.get("descuento"), "descuento");
            if (descuento < 0 || descuento > 90) {
                throw new BadRequestException("El descuento debe estar entre 0 y 90");
            }
            existente.setDescuento(descuento);
        }
        if (campos.containsKey("stock")) {
            int stock = entero(campos.get("stock"), "stock");
            if (stock < 0 || stock > 100_000) {
                throw new BadRequestException("El stock debe estar entre 0 y 100.000");
            }
            existente.setStock(stock);
        }
        return guardar(existente);
    }

    /**
     * Descuenta el stock de varios productos de una vez (lo llama el servicio de compras).
     * Si alguno no alcanza, no se descuenta ninguno.
     */
    @Transactional
    public void descontarStock(List<Map<String, Object>> items) {
        for (Map<String, Object> item : items) {
            Long id = (long) entero(item.get("productoId"), "productoId");
            int cantidad = entero(item.get("cantidad"), "cantidad");
            if (cantidad < 1) throw new BadRequestException("La cantidad debe ser al menos 1");
            if (productoRepository.descontarStock(id, cantidad) == 0) {
                Producto p = obtenerPorId(id);
                throw new BadRequestException(p.getStock() == 0
                        ? "\"" + p.getNombre() + "\" está agotado"
                        : p.getStock() == 1
                        ? "Solo queda 1 unidad de \"" + p.getNombre() + "\""
                        : "Solo quedan " + p.getStock() + " unidades de \"" + p.getNombre() + "\"");
            }
        }
    }

    @Transactional
    public void reponerStock(List<Map<String, Object>> items) {
        for (Map<String, Object> item : items) {
            Long id = (long) entero(item.get("productoId"), "productoId");
            int cantidad = entero(item.get("cantidad"), "cantidad");
            if (cantidad > 0) productoRepository.reponerStock(id, cantidad);
        }
    }

    private String texto(Object valor) {
        if (valor == null) return null;
        String t = valor.toString().trim();
        return t.isEmpty() ? null : t;
    }

    private int entero(Object valor, String campo) {
        try {
            return (int) Math.round(Double.parseDouble(valor.toString()));
        } catch (Exception e) {
            throw new BadRequestException("El campo " + campo + " debe ser numérico");
        }
    }

    public List<Producto> restablecerPrecios() {
        List<Producto> todos = productoRepository.findAll();
        todos.forEach(p -> {
            p.setDescuento(0);
            p.setPrecio(p.getPrecioOriginal());
        });
        return productoRepository.saveAll(todos);
    }

    public void eliminar(Long id) {
        productoRepository.delete(obtenerPorId(id));
    }
}