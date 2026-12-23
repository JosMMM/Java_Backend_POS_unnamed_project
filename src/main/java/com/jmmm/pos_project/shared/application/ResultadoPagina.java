package com.jmmm.pos_project.shared.application;

import java.util.List;

// Contrato que pueden usar diferentes modulos cuando puede haber una gran cantidad de elementos
// y es necesario agregar una paginacion para consultas
// Declara lista con una cantidad limitada de elementos y metadatos de la paginacion

public record ResultadoPagina<T>(

    List<T> elementos, // <--- lista de tipos genericos para poder regresar cualquier tipo de elemento
    int pagina,
    int tamano,
    long totalElementos,
    int totalPaginas
) {}
