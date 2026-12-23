package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.CategoriaJpaEntity;


public interface CategoriaJpaRepository extends JpaRepository<CategoriaJpaEntity, UUID> {

    public Optional<CategoriaJpaEntity> findByNombreIgnoreCase(String nombre);
    
    public boolean existsByNombreIgnoreCase(String nombre);

    public List<CategoriaJpaEntity> findByActivoOrderByNombre(boolean activo);

    public boolean existsByNombreIgnoreCaseAndIdNot(String nombre, UUID id);
}
