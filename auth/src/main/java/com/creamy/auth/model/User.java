package com.creamy.auth.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    // ADMIN | USER
    @Column(nullable = false)
    private String role;

    @Column(length = 50)
    private String nombre;

    @Column(length = 100)
    private String apellidos;

    @Column(length = 9)
    private String run;

    @Column(length = 100)
    private String comuna;

    @Column(length = 300)
    private String direccion;
}
