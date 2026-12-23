package com.jmmm.pos_project.catalogo.infrastructure.adapter.in.rest.dto;

public record DesactivarProductoPatchRequest(

    boolean liberarCodigoBarras
) {}