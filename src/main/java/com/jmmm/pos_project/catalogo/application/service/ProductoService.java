package com.jmmm.pos_project.catalogo.application.service;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.catalogo.application.port.in.ConsultarProductosQuery;
import com.jmmm.pos_project.catalogo.application.port.in.GestionarProductosUseCase;
import com.jmmm.pos_project.catalogo.application.port.out.CategoriaRepository;
import com.jmmm.pos_project.catalogo.application.port.out.PermisosCatalogo;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoConsultasPaginadas;
import com.jmmm.pos_project.catalogo.application.port.out.ProductoRepository;
import com.jmmm.pos_project.catalogo.application.port.out.VerificadorPermisos;
import com.jmmm.pos_project.catalogo.domain.categoria.Categoria;
import com.jmmm.pos_project.catalogo.domain.exception.CategoriaNoEncontradaException;
import com.jmmm.pos_project.catalogo.domain.exception.ProductoNoEncontradoException;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.shared.application.ResultadoPagina;
import com.jmmm.pos_project.shared.application.SolicitudPagina;
import com.jmmm.pos_project.shared.domain.valueObject.Dinero;
import com.jmmm.pos_project.shared.domain.valueObject.DineroMapper;
import com.jmmm.pos_project.shared.exception.ConflictException;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;
import com.jmmm.pos_project.shared.exception.UnauthorizedException;


@Service
public class ProductoService implements GestionarProductosUseCase, ConsultarProductosQuery {
    
    private final ProductoRepository productoRepo;
    private final CategoriaRepository categoriaRepo;
    private final VerificadorPermisos verificador;
    private final ProductoConsultasPaginadas consultasPaginadas;

    public ProductoService(ProductoRepository productoRepo, CategoriaRepository categoriaRepo, 
        VerificadorPermisos verificador, ProductoConsultasPaginadas consultasPaginadas){
        
        this.productoRepo = productoRepo;
        this.categoriaRepo = categoriaRepo;
        this.verificador = verificador;
        this.consultasPaginadas = consultasPaginadas;
    }

    private void comprobarCategoriaActiva(UUID id){
        if(id != null){
            Categoria cate = categoriaRepo.buscarPorId(id)
                .orElseThrow(() -> new CategoriaNoEncontradaException(id.toString()));

            if (!cate.isActivo()) throw new ReglaDeNegocioException("La categoria seleccionada esta desactivada");
        }
    }

    @Override
    // El controller invoca al caso de uso de crear un producto cuando recibe un post con contenido
    // sping enlaza la implementacion del caso de uso con este metodo que coordina el dominio
    // reglas de unicidad necesarias del dominio e invoca metodos de contrato del repository
    // para persistir o recuperar lo que sea necesario sin llamar a la implementacion directamente
    public Producto crearProducto(UUID idUsuario, UUID idSesion, UUID idCategoria, boolean retornable,
        BigDecimal importeRetornable, String codigoBarras, String nombre, String descripcion,
        BigDecimal precioPublico, BigDecimal precioMayoreo){
        
        // bosquejo de como se deberia validar que el usuario existe y tiene el permiso necesario
        // deberia hacerse en 2 pasos: validar usuario existente activo y que tenga el permiso o rol necesario
        // distincion de unauthorized vs forbidden
        if(!verificador.autenticar(idUsuario, PermisosCatalogo.CREAR_PRODUCTO))
            throw new UnauthorizedException("Accion crear producto no validada para el usuario");
        
        comprobarCategoriaActiva(idCategoria);
        // primero crear la entidad dominio y despues verificar unicidad para evitar que se rompa
        // si los parametros como strings no estan normalizados y no detectarian que son el mismo
        Producto nuevoProducto = Producto.crear(idCategoria, retornable, DineroMapper.toDinero(importeRetornable), 
            codigoBarras, nombre, descripcion, DineroMapper.toDinero(precioPublico), DineroMapper.toDinero(precioMayoreo));

        if(productoRepo.existeCodigoBarras(nuevoProducto.getCodigoBarras())) throw new ConflictException("Ya existe un producto con este codigo de barras");
        if(productoRepo.existePorNombre(nuevoProducto.getNombre())) throw new ConflictException("Ya existe un producto con este nombre");
        
        return productoRepo.guardar(nuevoProducto);
    }

    @Override
    public Producto actualizarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, String nuevoNombre,
        String nuevoCodigoBarras, String nuevaDescripcion, UUID nuevaIdCategoria, boolean nuevoEsRetornable,
        BigDecimal nuevoImporteRetornable) {
            
        // validar usuario y permisos cuando exista
        if(!verificador.autenticar(idUsuario, PermisosCatalogo.EDITAR_PRODUCTO))
        throw new UnauthorizedException("Accion crear producto no validada para el usuario");

        boolean actualizado = false;

        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));

        nuevoNombre = nuevoNombre.strip();
        if (!nuevoNombre.equals(producto.getNombre())) {
            if (productoRepo.existeOtroPorNombre(nuevoNombre, idProducto)) throw new ConflictException("Ya existe otro producto activo con este nombre");
            producto.actualizarNombre(nuevoNombre); 
            actualizado = true;
        }

        nuevoCodigoBarras = nuevoCodigoBarras.strip();
        if (!nuevoCodigoBarras.equals(producto.getCodigoBarras())) {                              // antes estaba invertido
            if (productoRepo.existeOtroPorCodigoBarras(nuevoCodigoBarras, idProducto)) throw new ConflictException("Ya existe otro producto activo con este codigo de barras");
            producto.actualizarCodigoBarras(nuevoCodigoBarras); 
            actualizado = true;
        }

        // Descripcion es opcional y puede llegar vacia
        nuevaDescripcion = (nuevaDescripcion == null || nuevaDescripcion.isBlank()) ? null : nuevaDescripcion.strip();
        if (!Objects.equals(nuevaDescripcion, producto.getDescripcion())) { producto.actualizarDescripcion(nuevaDescripcion);
            actualizado = true; 
        }

        if (!Objects.equals(nuevaIdCategoria, producto.getIdCategoria())) {
            comprobarCategoriaActiva(nuevaIdCategoria);
            producto.actualizarCategoria(nuevaIdCategoria); 
            actualizado = true;                       
        }

        if(nuevoEsRetornable != producto.isRetornable()){
            
            producto.actualizarEsRetornable(nuevoEsRetornable);
            actualizado = true;
        }


        if((nuevoImporteRetornable != null && producto.getImporteRetornable() != null && nuevoImporteRetornable.compareTo(producto.getImporteRetornable().cantidad()) != 0)
            || (nuevoImporteRetornable != null && producto.getImporteRetornable() == null) || (nuevoImporteRetornable == null && producto.getImporteRetornable() != null)){
        
            producto.actualizarImporteRetornable(DineroMapper.toDinero(nuevoImporteRetornable));
            actualizado = true;
        }
        // aplica cambios si algo realmente se actualizo o solo devuelve el mismo producto
        return (actualizado) ? productoRepo.guardar(producto) : producto;
    }

    @Override
    public Producto actualizarPreciosProducto(UUID idUsuario, UUID idSesion, UUID idProducto, 
        BigDecimal nuevoPrecioPublico, BigDecimal nuevoPrecioMayoreo) {
        
        boolean actualizado = false;
        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));

        if(Dinero.de(nuevoPrecioPublico).compareTo(producto.getPrecioPublico()) != 0){
            
            producto.actualizarPrecioPublico(Dinero.de(nuevoPrecioPublico));
            actualizado = true;
        }

        if(((nuevoPrecioMayoreo != null && producto.getPrecioMayoreo() != null && nuevoPrecioMayoreo.compareTo(producto.getPrecioMayoreo().cantidad()) != 0))
            || (nuevoPrecioMayoreo != null && producto.getPrecioMayoreo() == null) || (nuevoPrecioMayoreo == null && producto.getPrecioMayoreo() != null)){
        
            producto.actualizarPrecioMayoreo(DineroMapper.toDinero(nuevoPrecioMayoreo));
            actualizado = true;
        }
        return (actualizado) ? productoRepo.guardar(producto) : producto;
    }

    @Override
    public Producto desactivarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, boolean liberarCodigoBarras) {
        
        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
        if(!producto.isActivo()) throw new ConflictException("Este producto ya esta desactivado");
        
        producto.desactivarProducto(liberarCodigoBarras);

        return productoRepo.guardar(producto);
    }

    @Override
    public Producto reactivarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, String nuevoCodigoBarras) {
        
        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
        if(producto.isActivo()) throw new ConflictException("Este producto ya esta activo");
        
        producto.activarProducto(nuevoCodigoBarras);
        if(productoRepo.existeOtroPorCodigoBarras(nuevoCodigoBarras, idProducto)) throw new ConflictException("Ya existe otro producto activo con el nuevo codigo de barras ingresado");
        
        if(producto.getIdCategoria() != null) comprobarCategoriaActiva(producto.getIdCategoria());

        return productoRepo.guardar(producto);
    }

    @Override
    public Producto obtenerProducto(UUID idProducto) {
        
        return productoRepo.buscarPorId(idProducto)
        .orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
    }

    @Override
    public Producto buscarProductoPorCodigoBarras(String codigoBarras) {

        Optional<Producto> producto = productoRepo.buscarPorCodigoBarras(codigoBarras.strip());
        if(!producto.isPresent() || !producto.get().isActivo()) throw new ProductoNoEncontradoException(codigoBarras);
        
        return producto.get();
    }

    @Override
    public ResultadoPagina<ProductoResumen> obtenerPaginaDeProductos(Boolean activos, SolicitudPagina solicitudPagina) {
        
        return consultasPaginadas.buscarPorActivo(activos, solicitudPagina);
    }

    @Override
    public ResultadoPagina<ProductoResumen> obtenerPaginaDeProductosPorCategoria(UUID idCategoria,
            SolicitudPagina solicitudPagina) {

            Categoria cate = categoriaRepo.buscarPorId(idCategoria)
            .orElseThrow(() -> new CategoriaNoEncontradaException(idCategoria.toString()));
        
        return consultasPaginadas.buscarPorIdCategoria(cate.getId(), solicitudPagina);
    }

    @Override
    public ResultadoPagina<ProductoResumen> obtenerPaginaDeProductosPorNombre(String texto, SolicitudPagina solicitudPagina) {
        
        // Sin texto de busqueda devuelve una pagina de productos activos sin ningun otro filtro
        if(texto == null || texto.isBlank()) return obtenerPaginaDeProductos(true, solicitudPagina);

        return consultasPaginadas.buscarPorNombre(texto, solicitudPagina);
    }
}