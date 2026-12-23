package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

// Creacion y actualizacion de detalles
public record CategoriaRequest(

    @NotBlank(message = "La categoria debe tener un nombre") String nombre,
    String descripcion
) {}