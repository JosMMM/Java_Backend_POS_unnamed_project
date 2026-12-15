package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;


public record ProductoResponse(
    UUID idProducto, 
    UUID idCategoria,
    boolean activo,
    boolean retornable,
    BigDecimal importeRetornable,
    String codigoBarras,
    String nombre,
    String descripcion,
    BigDecimal precioPublico,
    BigDecimal precioMayoreo,
    LocalDateTime fechaCreado,
    LocalDateTime fechaUltimaModificacion
) {

    public static ProductoResponse de(Producto producto){
        return new ProductoResponse(
        producto.getId(), 
        producto.getIdCategoria(), 
        producto.isActivo(),
        producto.isRetornable(), 
        producto.getImporteRetornable().cantidad(), 
        producto.getCodigoBarras(), 
        producto.getNombre(), 
        producto.getDescripcion(), 
        producto.getPrecioPublico().cantidad(), 
        producto.getPrecioMayoreo().cantidad(), 
        producto.getFechaCreado(), 
        producto.getFechaUltimaModificacion());
    }
    
}
