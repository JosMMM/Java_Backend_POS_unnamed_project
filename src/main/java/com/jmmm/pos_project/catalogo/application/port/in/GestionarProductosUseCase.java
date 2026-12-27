package com.jmmm.pos_project.catalogo.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;

// en una implementacion mas pura de la arquitectura solo se debe declarar un caso de uso por interface con commands y results
public interface GestionarProductosUseCase {
    
    public Producto crearProducto(UUID idUsuario, UUID idSesion, UUID idCategoria,
        BigDecimal importeRetornable, String codigoBarras, String nombre, String descripcion,
        BigDecimal precioPublico, BigDecimal precioMayoreo);

    public Producto actualizarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, String nuevoNombre,
        String nuevoCodigoBarras, String nuevaDescripcion, UUID nuevaIdCategoria,
        BigDecimal nuevoImporteRetornable);
    
    public Producto actualizarPreciosProducto(UUID idUsuario, UUID idSesion, UUID idProducto,
        BigDecimal nuevoPrecioPublico, BigDecimal nuevoPrecioMayoreo);

    public Producto desactivarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, boolean liberarCodigoBarras);

    public Producto reactivarProducto(UUID idUsuario, UUID idSesion, UUID idProducto, String nuevoCodigoBarras);

    public Producto liberarCodigoBarrasDeProductoDesactivado(UUID idUsuario, UUID idSesion, UUID idProducto);
}
