package com.jmmm.pos_project.catalogo.application.port.in;


import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;

public interface  GestionarImagenesProductoUseCase {
    
    public Producto agregarImagenProducto(UUID idUsuario, UUID idSesion, UUID idProducto, String pathRelativo);

    public Producto removerImagenProducto(UUID idUsuario, UUID idSesion, UUID idProducto, int posicion);
}
