package com.jmmm.pos_project.catalogo.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;

// Por practicidad se usara una interface unica para todas las acciones
// en una implementacion mas pura se deberia crear una interface por cada accion
// y utilizar commands en vez de parametros simples ademas de devolver results en los metodos
public interface ProductoUseCases {
    
    public Producto crearProducto(UUID idUsuario, UUID idSesion,
            UUID idCategoria, boolean retornable, BigDecimal importeRetornable,
            String codigoBarras, String nombre, String descripcion,
            BigDecimal precioPublico, BigDecimal precioMayoreo);

    
}
