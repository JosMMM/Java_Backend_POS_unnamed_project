package com.jmmm.pos_project.catalogo.application.port.in;

import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;

public interface  GestionarCategoriasUseCase {
    
    public Categoria crearCategoria(UUID idUsuario, UUID idSesion, String nombre, String descripcion);

    public Categoria actualizarCategoria(UUID idUsuario, UUID idSesion, UUID idCategoria,
        String nuevoNombre, String nuevaDescripcion);

    public Categoria desactivarCategoria(UUID idUsuario, UUID idSesion, UUID id);

    public Categoria reactivarCategoria(UUID idUsuario, UUID idSesion, UUID id);
}