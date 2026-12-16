package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.CategoriaJpaEntity;


public interface CategoriaJpaRepository extends JpaRepository<CategoriaJpaEntity, UUID> {

    public Optional<CategoriaJpaEntity> findByNombreIgnoreCase(String nombre);
    
    // Deberia devolver true cuando en la lista de productos filtrados por id categoria
    // exista uno que este activo
    @Query("""
        SELECT CASE WHEN COUNT(p) > 0
        THEN TRUE ELSE FALSE END
        FROM ProductoJpaEntity p
        WHERE p.id_categoria = :id
        AND p.esta_activo = TRUE
    """)
    public boolean tieneProductosActivos(UUID id);
    
    public boolean existsByNombreIgnoreCase(String nombre);

    public List<CategoriaJpaEntity> findByActivoIsTrueAndOrderByNombre(boolean activo);


}
