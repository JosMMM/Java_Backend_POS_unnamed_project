package com.jmmm.pos_project.catalogo.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;

/**
 * Representa el contrato para el funcionamiento del servicio de producto que debe implementar infraestructure
 */
public interface CategoriaRepository {
    
    public Categoria guardar(Categoria categoria);

    public Optional<Categoria> buscarPorId(UUID id);

    public boolean existeNombre(String nombre);

    public List<Categoria> buscarPorActivoOrdenadas(boolean activo);

    public List<Categoria> buscarTodas();

    public boolean existeOtroPorNombre(String nombre, UUID idExcluir);
}
