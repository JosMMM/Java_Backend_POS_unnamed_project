package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProductoPreciosPatchRequest(
    
    @NotNull(message =  "Se debe ingresar un precio al publico del producto")
    @Positive(message = "El precio al publico del producto debe ser mayor a cero")
    BigDecimal precioPublico,

    BigDecimal precioMayoreo
) {}