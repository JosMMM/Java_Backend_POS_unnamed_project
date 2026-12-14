package com.jmmm.pos_project.catalogo.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;

@Repository
public interface CategoriaJpaRepository extends JpaRepository<Categoria, UUID> {

    Optional<Categoria> findByNombre(String nombre);
    
    
}
