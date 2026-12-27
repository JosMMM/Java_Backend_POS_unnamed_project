package com.jmmm.pos_project.catalogo.infrastructure.adapter.out.persistence;

import static com.jmmm.pos_project.shared.util.LogColor.MAGENTA;
import static com.jmmm.pos_project.shared.util.LogColor.RESET;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoConsultasPaginadas;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoRepository;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.catalogo.infrastructure.adapter.out.entity.ProductoJpaEntity;
import com.jmmm.pos_project.shared.application.SolicitudPagina;

import lombok.extern.slf4j.Slf4j;

import com.jmmm.pos_project.shared.application.ResultadoPagina;

@Repository
@Slf4j
public class ProductoPersistenceAdapter implements ProductoRepository, ProductoConsultasPaginadas {

    
    private final ProductoJpaRepository jpaRepo;
    private final ProductoMapper mapper;

    public ProductoPersistenceAdapter(ProductoJpaRepository jpaRepo , ProductoMapper mapper){
        this.jpaRepo = jpaRepo;
        this.mapper = mapper;
    }

    private Pageable aPageable(SolicitudPagina paginable){
        Sort orden = Sort.by(ProductoJpaEntity::getNombre).and(Sort.by(ProductoJpaEntity::getId)).ascending();
        return PageRequest.of(paginable.pagina(), paginable.tamano(), orden);
    }

    private ResultadoPagina<ProductoResumen> aResultadoPagina(Page<ProductoResumen> page){
        List<ProductoResumen> listaResultados = List.copyOf(page.getContent());
        return new ResultadoPagina<>(listaResultados, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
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

    // DE CONSULTA
    @Override
    public ResultadoPagina<ProductoResumen> buscarPorNombre(String nombre, SolicitudPagina solicitudPagina) {
        
        Page<ProductoResumen> paginaResultados = jpaRepo.findByNombreContainingIgnoreCaseAndActivoTrue(nombre, aPageable(solicitudPagina));

        return aResultadoPagina(paginaResultados);
    }
    // DE CONSULTA
    @Override
    public ResultadoPagina<ProductoResumen> buscarPorIdCategoria(UUID idCategoria, SolicitudPagina solicitudPagina) {
        
        Page<ProductoResumen> paginaResultados = jpaRepo.findByIdCategoriaAndActivoTrue(idCategoria, aPageable(solicitudPagina));

        return aResultadoPagina(paginaResultados);
    }
    // DE CONSULTA
    @Override
    public ResultadoPagina<ProductoResumen> buscarPorActivo(Boolean activo, SolicitudPagina solicitudPagina) {
       
        Page<ProductoResumen> paginaResultados = (activo == null) ? jpaRepo.recuperarTodoPaginado(aPageable(solicitudPagina)) : jpaRepo.findByActivo(activo, aPageable(solicitudPagina));
        
        return aResultadoPagina(paginaResultados);
    }

    @Override
    public Producto guardar(Producto producto) {
        log.info(MAGENTA + "PERSITIENDO PRODUCTO CON ID " + producto.getId() + " EN LA BASE DE DATOS" + RESET);
        return mapper.toDomain(jpaRepo.save(mapper.toEntity(producto)));
    }

    @Override
    public boolean existeCodigoBarras(String codigoBarras) {
        return jpaRepo.existsByCodigoBarras(codigoBarras);
    }

    @Override
    public boolean existePorNombre(String nombre) {
       return jpaRepo.existsByNombreIgnoreCase(nombre);
    }

    @Override
    public boolean existeOtroPorNombre(String nombre, UUID idExcluido) {
        return jpaRepo.existsByNombreIgnoreCaseAndIdNot(nombre, idExcluido);
    }

    @Override
    public boolean existeOtroPorCodigoBarras(String codigoBarras, UUID idExcluido) {
        return jpaRepo.existsByCodigoBarrasAndIdNot(codigoBarras, idExcluido);
    }

    @Override
    public boolean existenActivosEnCategoria(UUID idCategoria) {
       
        return jpaRepo.existsByIdCategoriaAndActivoIsTrue(idCategoria);
    }
}

   /* 
    @Override
    public ResultadoPagina<ProductoResumen> buscarProductos(String texto, UUID idCategoria, Boolean activos, SolicitudPagina pagina){
        // Convertir mi solicitudPagina al de spring

        Sort orden = Sort.by(ProductoJpaEntity::getNombre).and(Sort.by(ProductoJpaEntity::getId)).ascending();
        Pageable pageable = PageRequest.of(pagina.pagina(), pagina.tamano(), orden);
        // ejecutar la busqueda filtrada paginada y resumida
        Page<ProductoResumen> page = jpaRepo.buscar(texto, idCategoria, activos, pageable);

        // convertir page a resultadoPagina
        List<ProductoResumen> listaResultrados = List.copyOf(page.getContent());

        return new ResultadoPagina<>(listaResultrados, page.getNumber(), page.getSize(), page.getTotalElements());
    }
    */