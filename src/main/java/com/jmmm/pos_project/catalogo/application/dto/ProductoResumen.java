package com.jmmm.pos_project.catalogo.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

// Proyeccion de Producto para consultas mas grandes tratando de ahorrar memoria en el cliente
// Por ejemplo no se cargan imagenes aunque no son muchas no son necesarias en una lista paginada que no se va a mostrar
public record ProductoResumen (
    UUID id, 
    String codigoBarras, 
    String nombre, 
    BigDecimal precioPublico,
    UUID idCategoria, 
    boolean retornable, 
    boolean activo
){}