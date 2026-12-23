package com.jmmm.pos_project.catalogo.application.port.in;

import java.util.List;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;

public interface ConsultarCategoriasQuery {
    
    public Categoria obtenerCategoria(UUID idCategoria);

    public List<Categoria> listarCategorias(boolean activo); 

    public List<Categoria> listarTodasCategorias(); // falta en repository
}
