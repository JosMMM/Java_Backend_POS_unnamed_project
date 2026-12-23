package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;

public record CategoriaResponse(

    UUID id,
    String nombre,
    String descripcion,
    boolean activo,
    LocalDateTime fechaCreado,
    LocalDateTime fechaUltimaModificacion
) {

    public static CategoriaResponse de(Categoria categoria){

        return new CategoriaResponse(
        categoria.getId(),
        categoria.getNombre(),
        categoria.getDescripcion(), 
        categoria.isActivo(),
        categoria.getFechaCreado(),
        categoria.getFechaUltimaModificacion());
    }
}