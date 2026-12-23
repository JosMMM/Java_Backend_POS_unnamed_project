package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record ProductoPatchRequest(

    @NotBlank(message = "El nombre de un producto no puede quedar vacio") String nuevoNombre,
    @NotBlank(message = "El codigo de barras de un producto no puede quedar vacia") String nuevoCodigoBarras, 
    String nuevaDescripcion, 
    UUID nuevaIdCategoria, 
    boolean nuevoEsRetornable, 
    BigDecimal nuevoImporteRetornable
) {
    
}
