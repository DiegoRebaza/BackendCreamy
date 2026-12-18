package com.creamy.contenido.service;

import com.creamy.contenido.exception.BadRequestException;
import com.creamy.contenido.exception.ResourceNotFoundException;
import com.creamy.contenido.model.Blog;
import com.creamy.contenido.model.MensajeContacto;
import com.creamy.contenido.repository.BlogRepository;
import com.creamy.contenido.repository.MensajeContactoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ContenidoService {

    private final BlogRepository blogRepository;
    private final MensajeContactoRepository mensajeRepository;

    // Blog
    public List<Blog> listarBlogs() {
        return blogRepository.findAllByOrderByFechaDesc();
    }

    public Blog obtenerBlogPorId(Long id) {
        return blogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artículo de blog no encontrado con id: " + id));
    }

    public List<Blog> listarBlogsPorCategoria(String categoria) {
        return blogRepository.findByCategoriaOrderByFechaDesc(categoria);
    }

    @Transactional
    public Blog crearBlog(Blog blog) {
        blog.setId(null);
        return blogRepository.save(normalizar(blog));
    }

    @Transactional
    public Blog actualizarBlog(Long id, Blog datos) {
        Blog blog = obtenerBlogPorId(id);
        normalizar(datos);
        blog.setTitulo(datos.getTitulo());
        blog.setResumen(datos.getResumen());
        blog.setCategoria(datos.getCategoria());
        blog.setFecha(datos.getFecha());
        blog.setAutor(datos.getAutor());
        blog.setMinutos(datos.getMinutos());
        blog.setImagen(datos.getImagen());
        blog.setAlt(datos.getAlt());
        blog.getContenido().clear();
        blog.getContenido().addAll(datos.getContenido());
        return blogRepository.save(blog);
    }

    @Transactional
    public void eliminarBlog(Long id) {
        blogRepository.delete(obtenerBlogPorId(id));
    }

    // Quita espacios sobrantes y párrafos vacíos; la fecha por defecto es hoy
    private Blog normalizar(Blog blog) {
        blog.setTitulo(blog.getTitulo().trim());
        blog.setResumen(blog.getResumen().trim());
        blog.setCategoria(blog.getCategoria().trim());
        blog.setAutor(blog.getAutor().trim());
        if (blog.getFecha() == null) blog.setFecha(LocalDate.now());
        if (blog.getAlt() == null || blog.getAlt().isBlank()) blog.setAlt(blog.getTitulo());
        List<String> parrafos = new ArrayList<>(blog.getContenido().stream()
                .filter(t -> t != null && !t.isBlank())
                .map(String::trim)
                .toList());
        if (parrafos.isEmpty()) {
            throw new BadRequestException("El artículo debe tener al menos un párrafo de contenido");
        }
        blog.setContenido(parrafos);
        return blog;
    }

    // Contacto
    @Transactional
    public MensajeContacto guardarMensaje(MensajeContacto mensaje) {
        return mensajeRepository.save(mensaje);
    }

    public List<MensajeContacto> listarMensajes() {
        return mensajeRepository.findAllByOrderByFechaEnvioDesc();
    }

    public MensajeContacto obtenerMensajePorId(Long id) {
        return mensajeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mensaje no encontrado con id: " + id));
    }
}