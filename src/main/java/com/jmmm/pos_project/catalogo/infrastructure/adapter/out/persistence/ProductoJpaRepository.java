package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.ProductoJpaEntity;

import java.util.List;


public interface ProductoJpaRepository extends JpaRepository<ProductoJpaEntity, UUID> {

    Optional<ProductoJpaEntity> findByCodigoBarras(String codigoBarras);
    // encontrar por nombre sin distinguir de mayusculas
    List<ProductoJpaEntity> findByNombreIgnoreCase(String nombre);

    List<ProductoJpaEntity> findByIdCategoria(UUID idCategoria);

    List<ProductoJpaEntity> findByActivo(boolean activo);

    boolean existsByCodigoBarras(String codigoBarras);
    // Encontrar si existe otro producto con codigo de barras igual, se excluye el propio producto
    // que se desea comprobar mediante su id
    boolean existsByCodigoBarrasAndIdNot(String codigoBarras, UUID id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, UUID id);
    // Para comprobar si una categoria tiene productos activos al momento de desactivarlo
    // no se agrega el parametro boolean, ya lo incluye el nombre y se inerpreta en la query
    boolean existsByIdCategoriaAndActivoIsTrue(UUID idCategoria);
}