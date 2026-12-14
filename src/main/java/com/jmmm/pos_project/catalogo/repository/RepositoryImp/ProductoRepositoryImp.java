package com.jmmm.pos_project.catalogo.repository.RepositoryImp;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;

import com.jmmm.pos_project.catalogo.domain.producto.Imagen;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.repository.DomainRepository.ProductoRepository;
import com.jmmm.pos_project.catalogo.repository.Entity.ProductoJpaEntity;
import com.jmmm.pos_project.catalogo.repository.JpaRepository.ProductoJpaRepository;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

public class ProductoRepositoryImp implements ProductoRepository {

    
    private final ProductoJpaRepository jpaRepo;

    public ProductoRepositoryImp(ProductoJpaRepository jpaRepo){
        this.jpaRepo = jpaRepo;
    }

    private Producto toDomain(ProductoJpaEntity entidad){
        return Producto.reconstruir(entidad.getId(), entidad.getIdCategoria(), entidad.isActivo(),
         entidad.isRetornable(), Dinero.de(entidad.getImporteRetornable()), entidad.getCodigoBarras(), 
         entidad.getNombre(), entidad.getDescripcion(), Dinero.de(entidad.getPrecioPublico()), 
         Dinero.de(entidad.getPrecioMayoreo()), entidad.getImagenes(), entidad.getFechaCreado(), 
         entidad.getFechaUltimaModificacion());
    }

    private ProductoJpaEntity toEntity(Producto dominio){
        ArrayList<Imagen> a = new ArrayList<>(dominio.getImagenes());

        return new ProductoJpaEntity(dominio.getId(), dominio.getIdCategoria(), dominio.isActivo(),
         dominio.isRetornable(), dominio.getCodigoBarras(), dominio.getImporteRetornable().cantidad(), 
         dominio.getNombre(), dominio.getDescripcion(), dominio.getPrecioPublico().cantidad(), 
         dominio.getPrecioMayoreo().cantidad(), a, dominio.getFechaCreado(),
         dominio.getFechaUltimaModificacion());
    }

    @Override
    public Optional<Producto> buscarPorId(UUID id) {
        return jpaRepo.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Producto> buscarPorCodigoBarras(String codigoBarras) {
        return jpaRepo.findByCodigoBarras(codigoBarras).map(this::toDomain);
    }

    @Override
    public List<Producto> buscarPorNombre(String nombre) {
        return jpaRepo.findByNombre(nombre).stream().map(this::toDomain).toList();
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
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'guardar'");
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
