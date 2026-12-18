package com.creamy.contenido.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "blogs")
@Data
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El título es obligatorio")
    @Size(min = 5, max = 200, message = "El título debe tener entre 5 y 200 caracteres")
    private String titulo;

    @NotBlank(message = "El resumen es obligatorio")
    @Size(max = 400, message = "El resumen admite hasta 400 caracteres")
    @Column(columnDefinition = "TEXT")
    private String resumen;

    @NotBlank(message = "La categoría es obligatoria")
    @Size(max = 50, message = "La categoría admite hasta 50 caracteres")
    private String categoria;

    private LocalDate fecha = LocalDate.now();

    @NotBlank(message = "El autor es obligatorio")
    @Size(max = 100, message = "El autor admite hasta 100 caracteres")
    private String autor;

    @NotNull(message = "Los minutos de lectura son obligatorios")
    @Min(value = 1, message = "Mínimo 1 minuto de lectura")
    @Max(value = 120, message = "Máximo 120 minutos de lectura")
    private Integer minutos;

    // Ruta, URL o foto subida desde el panel (data URL), por eso es LONGTEXT
    @NotBlank(message = "La imagen es obligatoria")
    @Column(columnDefinition = "LONGTEXT")
    private String imagen;

    @Size(max = 150, message = "El texto alternativo admite hasta 150 caracteres")
    private String alt;

    @NotEmpty(message = "El artículo debe tener al menos un párrafo de contenido")
    @Size(max = 40, message = "El artículo admite hasta 40 párrafos")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "blog_parrafos", joinColumns = @JoinColumn(name = "blog_id"))
    @OrderColumn(name = "orden")
    @Column(name = "texto", columnDefinition = "TEXT")
    private List<String> contenido;
}