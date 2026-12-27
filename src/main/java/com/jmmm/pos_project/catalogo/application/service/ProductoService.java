package com.jmmm.pos_project.catalogo.application.service;

import static com.jmmm.pos_project.shared.util.LogColor.AZUL;
import static com.jmmm.pos_project.shared.util.LogColor.RESET;
import static com.jmmm.pos_project.shared.util.LogColor.VERDE;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.catalogo.application.port.in.ConsultarProductosQuery;
import com.jmmm.pos_project.catalogo.application.port.in.GestionarProductosUseCase;
import com.jmmm.pos_project.catalogo.application.port.out.AutenticadorSesion;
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
import com.jmmm.pos_project.shared.exception.ForbiddenException;
import com.jmmm.pos_project.shared.exception.ReglaDeNegocioException;
import com.jmmm.pos_project.shared.exception.UnauthorizedException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ProductoService implements GestionarProductosUseCase, ConsultarProductosQuery {
    
    private final ProductoRepository productoRepo;
    private final CategoriaRepository categoriaRepo;
    private final VerificadorPermisos verificador;
    private final ProductoConsultasPaginadas consultasPaginadas;
    private final AutenticadorSesion autenticador;

    public ProductoService(ProductoRepository productoRepo, CategoriaRepository categoriaRepo, 
        VerificadorPermisos verificador, ProductoConsultasPaginadas consultasPaginadas, AutenticadorSesion autenticador){
        
        this.productoRepo = productoRepo;
        this.categoriaRepo = categoriaRepo;
        this.verificador = verificador;
        this.consultasPaginadas = consultasPaginadas;
        this.autenticador = autenticador;
    }

    private void comprobarCategoriaActiva(UUID id){
        if(id != null){
            Categoria cate = categoriaRepo.buscarPorId(id)
                .orElseThrow(() -> new CategoriaNoEncontradaException(id.toString()));

            if (!cate.isActivo()) throw new ReglaDeNegocioException("La categoria seleccionada esta desactivada");
        }
    }

    // bosquejo de como se deberia validar que el usuario existe y tiene el permiso necesario
    // deberia hacerse en 2 pasos: validar usuario existente activo y que tenga el permiso o rol necesario
    // distincion de unauthorized vs forbidden
    private void validar(UUID idUsuario, UUID idSesion, PermisosCatalogo permiso, String accion){

        if(!autenticador.autenticarSesion(idUsuario, idSesion))
           throw new UnauthorizedException("No se pudo autenticar el usuario o sesion");

        if(!verificador.verificarPermiso(idUsuario, permiso))
            throw new ForbiddenException("Accion "+accion+" no permitida para el usuario");
    }

    @Override
    // El controller invoca al caso de uso de crear un producto cuando recibe un post con contenido
    // sping enlaza la implementacion del caso de uso con este metodo que coordina el dominio
    // reglas de unicidad necesarias del dominio e invoca metodos de contrato del repository
    // para persistir o recuperar lo que sea necesario sin llamar a la implementacion directamente
    public Producto crearProducto(UUID idUsuario, UUID idSesion, UUID idCategoria,
        BigDecimal importeRetornable, String codigoBarras, String nombre, String descripcion,
        BigDecimal precioPublico, BigDecimal precioMayoreo){
       
        log.info(AZUL + "Validando usuario con id " + idUsuario + " y sesion con id " + idSesion + " para crear producto" + RESET);
        validar(idUsuario, idSesion, PermisosCatalogo.CREAR_PRODUCTO, "crear producto");
        log.info(VERDE + "Autenticacion completada" + RESET);
        
        comprobarCategoriaActiva(idCategoria);
        // primero crear la entidad dominio y despues verificar unicidad para evitar que se rompa
        // si los parametros como strings no estan normalizados y no detectarian que son el mismo
        Producto nuevoProducto = Producto.crear(idCategoria, DineroMapper.toDinero(importeRetornable), 
            codigoBarras, nombre, descripcion, DineroMapper.toDinero(precioPublico), DineroMapper.toDinero(precioMayoreo));

        if(productoRepo.existeCodigoBarras(nuevoProducto.getCodigoBarras())) throw new ConflictException("Ya existe un producto con este codigo de barras");
        if(productoRepo.existePorNombre(nuevoProducto.getNombre())) throw new ConflictException("Ya existe un producto con este nombre");
        
        log.info(VERDE + "Producto creado y validado con id: " + nuevoProducto.getId() + RESET);
        return productoRepo.guardar(nuevoProducto);
    }

    @Override
    public Producto actualizarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, String nuevoNombre,
        String nuevoCodigoBarras, String nuevaDescripcion, UUID nuevaIdCategoria,
        BigDecimal nuevoImporteRetornable) {
        
        log.info(AZUL + "Validando usuario con id " + idUsuario + " y sesion con id " + idSesion + " para editar producto" + RESET);
        validar(idUsuario, idSesion, PermisosCatalogo.EDITAR_PRODUCTO, "actualizar producto");
        log.info(VERDE + "Autenticacion completada" + RESET);

        // Simplificacion, obtener fechaUltimaModificacion y guardar antes de invocar metodos del dominio
        // Si algo verdaderamente cambio la fechaUltimaModificacion sera diferente
        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
        if(!producto.isActivo()) throw new ConflictException("No se puede editar un producto desactivado, solo se puede liberar su codigo de barras");
        LocalDateTime antes = producto.getFechaUltimaModificacion();
 
        nuevoNombre = nuevoNombre.strip();
        if (productoRepo.existeOtroPorNombre(nuevoNombre, idProducto)) throw new ConflictException("Ya existe otro producto activo con este nombre");
        producto.actualizarNombre(nuevoNombre); 

        nuevoCodigoBarras = nuevoCodigoBarras.strip();
        if (productoRepo.existeOtroPorCodigoBarras(nuevoCodigoBarras, idProducto)) throw new ConflictException("Ya existe otro producto activo con este codigo de barras");
        producto.actualizarCodigoBarras(nuevoCodigoBarras); 
        
        nuevaDescripcion = (nuevaDescripcion == null || nuevaDescripcion.isBlank()) ? "" : nuevaDescripcion.strip();
        producto.actualizarDescripcion(nuevaDescripcion);
        
        comprobarCategoriaActiva(nuevaIdCategoria);
        producto.actualizarCategoria(nuevaIdCategoria);          
        
        producto.actualizarImporteRetornable(DineroMapper.toDinero(nuevoImporteRetornable));

        Boolean tieneCambios = antes.isEqual(producto.getFechaUltimaModificacion());
        log.info(VERDE + "Modificaciones validadas para el producto con id " + producto.getId() + " y tiene cambios " + tieneCambios + RESET );
        // aplica cambios si algo realmente se actualizo o solo devuelve el mismo producto
        return (tieneCambios) ? producto : productoRepo.guardar(producto);
    }

    @Override
    public Producto actualizarPreciosProducto(UUID idUsuario, UUID idSesion, UUID idProducto, 
        BigDecimal nuevoPrecioPublico, BigDecimal nuevoPrecioMayoreo) {
        
        log.info(AZUL + "Validando usuario con id " + idUsuario + " y sesion con id " + idSesion + " para actualizar precios de producto" + RESET);
        validar(idUsuario, idSesion, PermisosCatalogo.MODIFICAR_PRECIOS, "modificar precios de productos");
        log.info(VERDE + "Autenticacion completada" + RESET);

        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
        LocalDateTime antes = producto.getFechaUltimaModificacion();
            
        producto.actualizarPrecioPublico(Dinero.de(nuevoPrecioPublico));
        
        producto.actualizarPrecioMayoreo(DineroMapper.toDinero(nuevoPrecioMayoreo));

        Boolean tieneCambios = antes.isEqual(producto.getFechaUltimaModificacion());
        log.info(VERDE + "Modificaciones validadas para el producto con id " + producto.getId() + " y tiene cambios " + tieneCambios + RESET );
        return (tieneCambios) ?  producto : productoRepo.guardar(producto);
    }

    @Override
    public Producto desactivarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, boolean liberarCodigoBarras) {
        
        log.info(AZUL + "Validando usuario con id " + idUsuario + " y sesion con id " + idSesion + " para desactivar producto" + RESET);
        validar(idUsuario, idSesion, PermisosCatalogo.MODIFICAR_ESTADOS, "desactivar productos");
        log.info(VERDE + "Autenticacion completada" + RESET);

        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
        if(!producto.isActivo()) throw new ConflictException("Este producto ya esta desactivado");
        
        producto.desactivarProducto(liberarCodigoBarras);

        log.info(VERDE + "Producto desactivado con id " + producto.getId() + RESET );
        return productoRepo.guardar(producto);
    }

    @Override
    public Producto reactivarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, String nuevoCodigoBarras) {
        
        log.info(AZUL + "Validando usuario con id " + idUsuario + " y sesion con id " + idSesion + " para reactivar producto" + RESET);
        validar(idUsuario, idSesion, PermisosCatalogo.MODIFICAR_ESTADOS, "reactivar productos");
        log.info(VERDE + "Autenticacion completada" + RESET);

        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
        if(producto.isActivo()) throw new ConflictException("Este producto ya esta activo");
        
        nuevoCodigoBarras = (nuevoCodigoBarras == null || nuevoCodigoBarras.isBlank()) ? null : nuevoCodigoBarras.strip();
        producto.activarProducto(nuevoCodigoBarras);
        if(productoRepo.existeOtroPorCodigoBarras(producto.getCodigoBarras(), idProducto)) throw new ConflictException("Ya existe otro producto activo con el nuevo codigo de barras ingresado");
        
        if(producto.getIdCategoria() != null) comprobarCategoriaActiva(producto.getIdCategoria());
        log.info(VERDE + "Producto reactivado con id " + producto.getId() + RESET );
        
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

    @Override
    public Producto liberarCodigoBarrasDeProductoDesactivado(UUID idUsuario, UUID idSesion, UUID idProducto) {
       
        log.info(AZUL + "Validando usuario con id " + idUsuario + " y sesion con id " + idSesion + " para liberar codigo de barras de producto" + RESET);
        validar(idUsuario, idSesion, PermisosCatalogo.EDITAR_PRODUCTO, "liberar codigo de barras");
        log.info(VERDE + "Autenticacion completada" + RESET);

        Producto producto = productoRepo.buscarPorId(idProducto).orElseThrow(() -> new ProductoNoEncontradoException(idProducto.toString()));
        LocalDateTime antes = producto.getFechaUltimaModificacion();

        producto.liberarCodigoBarras();

        Boolean tieneCambios = antes.isEqual(producto.getFechaUltimaModificacion());
        log.info(VERDE + "Modificaciones validadas para el producto con id " + producto.getId() + " y tiene cambios " + tieneCambios + RESET );
        return (tieneCambios) ? producto : productoRepo.guardar(producto);
    }
}