package com.jmmm.pos_project.catalogo.application.port.out;

import java.util.UUID;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.shared.application.ResultadoPagina;
import com.jmmm.pos_project.shared.application.SolicitudPagina;

public interface  ProductoConsultasPaginadas {

    // Activo true, false o indiferente
    ResultadoPagina<ProductoResumen> buscarPorActivo(Boolean activo, SolicitudPagina pagina);
    
    // texto como parte del nombre del producto solo activos
    ResultadoPagina<ProductoResumen> buscarPorNombre(String texto, SolicitudPagina pagina);
    
    // por id de categoria de productos solo activos
    ResultadoPagina<ProductoResumen> buscarPorIdCategoria(UUID idCategoria, SolicitudPagina pagina);
}