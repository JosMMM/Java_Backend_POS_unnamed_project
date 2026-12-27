package com.jmmm.pos_project.catalogo.application.port.in;

import java.util.UUID;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.catalogo.domain.producto.Producto;
import com.jmmm.pos_project.shared.application.SolicitudPagina;
import com.jmmm.pos_project.shared.application.ResultadoPagina;

public interface  ConsultarProductosQuery {
    
    public Producto obtenerProducto(UUID idProducto);

    public ResultadoPagina<ProductoResumen> obtenerPaginaDeProductos(Boolean activos, SolicitudPagina solicitudPagina);

    public ResultadoPagina<ProductoResumen> obtenerPaginaDeProductosPorCategoria(UUID idCategoria, SolicitudPagina solicitudPagina);

    public ResultadoPagina<ProductoResumen> obtenerPaginaDeProductosPorNombre(String texto, SolicitudPagina solicitudPagina);

    // TODO implementar filtros opcionales
    //public ResultadoPagina<ProductoResumen> buscarProductos(String texto, UUID idCategoria, Boolean activos, SolicitudPagina pagina);

    public Producto buscarProductoPorCodigoBarras(String codigoBarras);
}
