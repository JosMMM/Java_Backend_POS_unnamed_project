package com.jmmm.pos_project.catalogo.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

// 
/**
 * 
 * Proyeccion de Producto para consultas grandes evitando asi saturar memoria en la aplicacion cliente/frontend
 * Por ejemplo no se cargan imagenes que aunque no son muchas no son necesarias en una busqueda paginada donde no son visibles
 * @param id
 * @param codigoBarras
 * @param nombre
 * @param precioPublico
 * @param idCategoria
 * @param activo
 */
public record ProductoResumen (
    UUID id, 
    String codigoBarras, 
    String nombre, 
    BigDecimal precioPublico,
    UUID idCategoria,  
    boolean activo
){}