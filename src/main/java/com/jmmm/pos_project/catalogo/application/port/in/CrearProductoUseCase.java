package com.jmmm.pos_project.catalogo.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;

// Para evitar seguir comlicando se usaran parametros y clases de retorno normales en lugar de commands y results
public interface CrearProductoUseCase {
    
    public Producto crearProducto(UUID idUsuario, UUID idSesion, UUID idCategoria, boolean retornable,
        BigDecimal importeRetornable, String codigoBarras, String nombre, String descripcion,
        BigDecimal precioPublico, BigDecimal precioMayoreo);
}
