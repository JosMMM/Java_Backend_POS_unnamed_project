package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.jmmm.pos_project.catalogo.application.port.out.ProductoRepository;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;

@Repository
public class ProductoPersistenceAdapter implements ProductoRepository {

    
    private final ProductoJpaRepository jpaRepo;
    private final ProductoMapper mapper;

    public ProductoPersistenceAdapter(ProductoJpaRepository jpaRepo , ProductoMapper mapper){
        this.jpaRepo = jpaRepo;
        this.mapper = mapper;
    }

    @Override
    public Optional<Producto> buscarPorId(UUID id) {
        // findById regresa un ProductoEnity pero el metodo implementado
        // necesita regresar un Producto del modelo de dominio por lo que
        // se mapea (convierte)
        return jpaRepo.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Producto> buscarPorCodigoBarras(String codigoBarras) {
        return jpaRepo.findByCodigoBarras(codigoBarras).map(mapper::toDomain);
    }

    @Override
    public List<Producto> buscarPorNombre(String nombre) {
        return jpaRepo.findByNombreIgnoreCase(nombre).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Producto> buscarPodIdCategoria(UUID idCategoria) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'buscarPodIdCategoria'");
    }

    @Override
    public List<Producto> buscarActivos() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'buscarActivos'");
    }

    @Override
    public Producto guardar(Producto producto) {
        return mapper.toDomain(jpaRepo.save(mapper.toEntity(producto)));
    }

    @Override
    public boolean existeCodigoBarras(String codigoBarras) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'existeCodigoBarras'");
    }

    @Override
    public boolean existenActivosEnCategoria(UUID idCategoria) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'existenActivosEnCategoria'");
    }

    @Override
    public List<Producto> buscarInactivos() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'buscarInactivos'");
    }

    @Override
    public boolean existePorNombre(String nombre) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'existePorNombre'");
    }

    @Override
    public boolean existeOtroPorNombre(String nombre, UUID idExcluido) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'existeOtroPorNombre'");
    }

    @Override
    public boolean existeOtroPorCodigoBarras(String codigoBarras, UUID idExcluido) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'existeOtroPorCodigoBarras'");
    }
    
}
