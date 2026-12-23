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

    // Despues vere como implementar filtros, no era tan simple como hacer nulo a un filtro sin agregar
    //public ResultadoPagina<ProductoResumen> buscarProductos(String texto, UUID idCategoria, Boolean activos, SolicitudPagina pagina);

    // Solo puede ser maximo 1 producto y se requiere todo el detalle del producto
    public Producto buscarProductoPorCodigoBarras(String codigoBarras);
}
