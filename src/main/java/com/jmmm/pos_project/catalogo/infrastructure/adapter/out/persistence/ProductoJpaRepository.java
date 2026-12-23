package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.ProductoJpaEntity;

public interface ProductoJpaRepository extends JpaRepository<ProductoJpaEntity, UUID> {

    Optional<ProductoJpaEntity> findByCodigoBarras(String codigoBarras);
    // encontrar por nombre sin distinguir de mayusculas
    Page<ProductoResumen> findByNombreContainingIgnoreCaseAndActivoTrue(String nombre, Pageable pageable);

    Page<ProductoResumen> findByIdCategoriaAndActivoTrue(UUID idCategoria, Pageable pageable);

    Page<ProductoResumen> findByActivo(boolean activo, Pageable pageable);

    boolean existsByCodigoBarras(String codigoBarras);
    // Encontrar si existe otro producto con codigo de barras igual, se excluye el propio producto
    // que se desea comprobar mediante su id
    boolean existsByCodigoBarrasAndIdNot(String codigoBarras, UUID id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, UUID id);
    // Para comprobar si una categoria tiene productos activos al momento de desactivarlo
    // no se agrega el parametro boolean, ya lo incluye el nombre y se inerpreta en la query
    boolean existsByIdCategoriaAndActivoIsTrue(UUID idCategoria);

    @Query("""
    select new com.jmmm.pos_project.catalogo.application.dto.ProductoResumen (p.id, p.codigoBarras, p.nombre, p.precioPublico, p.idCategoria, p.retornable, p.activo)
    from ProductoJpaEntity p
    """)
    Page<ProductoResumen> recuperarTodoPaginado(Pageable pageable);

}

// Tambien deberia de funcionar sin query al poner findAllBy(Pageable p)

    // NOTA IMPORTANTE: SE ROMPE SI ProductoResumen SE CAMBIA DE LUGAR, SI SE AGREGAN O ELIMINAN CAMPOS
    // EN EL RECORD O INCLUSO SI SE CAMBIAN DE POSICION
    /*@Query("""
    select new com.jmmm.pos_project.catalogo.application.port.out.ProductoResumen (p.id, p.codigoBarras, p.nombre, p.precioPublico, p.idCategoria, p.retornable, p.activo)
    from ProductoJpaEntity p
    where (:activo is null or p.activo = :activo)
        and (:idCategoria is null or p.idCategoria = :idCategoria)
        and (:texto is null or lower(p.nombre) like lower(concat('%', :texto, '%')))
    """)
    Page<ProductoResumen> buscar(String texto, UUID idCategoria, Boolean activo, Pageable pageable); */