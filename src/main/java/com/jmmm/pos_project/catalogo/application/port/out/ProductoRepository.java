package com.jmmm.pos_project.catalogo.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jmmm.pos_project.catalogo.domain.producto.Producto;

// El contraro de las acciones de persistencia que requiere el dominio, sin importar que tecnologia se implemente, por eso es interface

public interface ProductoRepository {
    
    public Optional<Producto> buscarPorId(UUID id);

    public Optional<Producto> buscarPorCodigoBarras(String codigoBarras);

    public Producto guardar(Producto producto);

    public boolean existeCodigoBarras(String codigoBarras);

    public boolean existePorNombre(String nombre);

    public boolean existeOtroPorNombre(String nombre, UUID idExcluido);

    public boolean existeOtroPorCodigoBarras(String codigoBarras, UUID idExcluido);

     public boolean existenActivosEnCategoria(UUID idCategoria);

    //public ResultadoPagina<ProductoResumen> buscarProductos(String texto, UUID idCategoria, Boolean activos, SolicitudPagina pagina);
}
