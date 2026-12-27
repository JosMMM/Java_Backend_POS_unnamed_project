package com.jmmm.pos_project.catalogo.application.port.out;

import java.util.UUID;

import com.jmmm.pos_project.catalogo.application.dto.ProductoResumen;
import com.jmmm.pos_project.shared.application.ResultadoPagina;
import com.jmmm.pos_project.shared.application.SolicitudPagina;

public interface  ProductoConsultasPaginadas {

    // Activo true, false o indiferente
    /**
     * Metodo de consulta para obtener una pagina de resultados de productos con informacion reducida
     * @param activo True, False o null para filtrar o no productos activos
     * @param pagina Record con el numero de pagina y tamaño de resultados solicitados
     * @return un ResultadoPagina conteniendo una lista de ProductoResumen y metados de la pagina
     */
    ResultadoPagina<ProductoResumen> buscarPorActivo(Boolean activo, SolicitudPagina pagina);
    
    /**
     * Metodo de consulta para obtener una pagina de resultados filtrados de productos solo activos con informacion reducida
     * @param texto String que representa la busqueda por nombre de productos
     * @param pagina Record con el numero de pagina y tamaño de resultados solicitados
     * @return un ResultadoPagina conteniendo una lista de ProductoResumen y metados de la pagina
     */
    ResultadoPagina<ProductoResumen> buscarPorNombre(String texto, SolicitudPagina pagina);
    
    /**
     * Metodo de consulta para obtener una pagina de resultados filtrados de productos solo activos con informacion reducida,
     * @param idCategoria Id de la categoria de los productos
     * @param pagina Record con el numero de pagina y tamaño de resultados solicitados
     * @return un ResultadoPagina conteniendo una lista de ProductoResumen y metados de la pagina
     */
    ResultadoPagina<ProductoResumen> buscarPorIdCategoria(UUID idCategoria, SolicitudPagina pagina);
}