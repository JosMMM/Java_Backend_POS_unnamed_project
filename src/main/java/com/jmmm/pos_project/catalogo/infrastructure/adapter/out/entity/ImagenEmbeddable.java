package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * 
 * Tabla de relacion con las imagenes de cada producto
 * @param pathRelativo ruta relativa de la imagen
 */
@Embeddable
public record ImagenEmbeddable(
    @Column(name = "path_relativo", nullable = false, length = 500) String pathRelativo
){}
