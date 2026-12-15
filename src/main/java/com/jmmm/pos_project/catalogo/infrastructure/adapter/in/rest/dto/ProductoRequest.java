package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProductoRequest(

    UUID idCategoria,

    @NotNull(message = "Se debe especificar si el producto es retornable o no") boolean retornable,

    @Positive(message =  "El precio de importe del producto debe ser mayor a cero")
    BigDecimal importeRetornable,

    @NotBlank(message = "Se debe ingresar un codigo de barras para el producto")
    String codigoBarras,

    @NotBlank(message = "Se debe ingresar un nombre al producto")
    String nombre,

    String descripcion,

    @NotNull(message =  "Se debe ingresar un precio al publico del producto")
    @Positive(message = "El precio al publico del producto debe ser mayor a cero")
    BigDecimal precioPublico,

    @Positive(message = "El precio al publico por mayoreo del producto debe ser mayor a cero")
    BigDecimal precioMayoreo

) {
    
}
