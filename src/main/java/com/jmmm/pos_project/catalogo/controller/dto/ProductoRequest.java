package com.jmmm.pos_project.catalogo.controller.dto;

import java.math.BigDecimal;

import com.jmmm.pos_project.shared.domain.valueObject.Dinero;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProductoRequest(

    @Size(max = 100, message = "El tamaño maximo del id de la categoria es de 100") String idCategoria,

    @NotNull(message = "Se debe especificar si el producto es retornable o no") boolean retornable,

    @Positive(message =  "El precio de importe del producto debe ser mayor a cero")
    BigDecimal importeRetornable,

    @NotEmpty(message = "Se debe ingresar un codigo de barras para el producto")
    @Size(max = 50, message = "El tamaño maximo del codigo de barras es de 50") 
    String codigoBarras,

    @NotEmpty(message = "Se debe ingresar un nombre al producto")
    @Size(min = 3, max = 200, message = "El tamaño del nombre del producto debe ser de 3 a 200")
    String nombre,

    @Size(max = 300, message = "El tamaño maximo de la descripcion del producto es de 300")
    String descripcion,

    @NotNull(message =  "Se debe ingresar un precio al publico del producto")
    @Positive(message = "El precio al publico del producto debe ser mayor a cero")
    Dinero precioPublico,

    @Positive(message = "El precio al publico por mayoreo del producto debe ser mayor a cero")
    Dinero precioMayoreo

) {
    
}
