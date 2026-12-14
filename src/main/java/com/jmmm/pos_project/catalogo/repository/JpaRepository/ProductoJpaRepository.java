package com.jmmm.pos_project.catalogo.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.repository.Entity.ProductoJpaEntity;

import java.util.List;


public interface ProductoJpaRepository extends JpaRepository<ProductoJpaEntity, UUID> {

    Optional<ProductoJpaEntity> findByCodigoBarras(String codigoBarras);

    List<ProductoJpaEntity> findByNombre(String nombre);

    List<ProductoJpaEntity> findByIdCategoria(UUID idCategoria);

    List<ProductoJpaEntity> findByActivo(boolean activo);

    boolean existsByCodigoBarras(String codigoBarras);

    boolean existsByCodigoBarrasNotId(String codigoBarras, UUID id);

    boolean existsByNombre(String nombre);

    boolean existsByNombreNotId(String nombre, UUID id);

    boolean existsByActivoAndIdCategoria(boolean activo, UUID idCategoria);
}