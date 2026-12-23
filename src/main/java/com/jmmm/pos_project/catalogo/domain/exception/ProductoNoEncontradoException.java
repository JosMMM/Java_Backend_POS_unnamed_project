package com.jmmm.pos_project.catalogo.domain.exception;

import com.jmmm.pos_project.shared.exception.RecursoNoEncontradoException;

public class ProductoNoEncontradoException extends RecursoNoEncontradoException {

    public ProductoNoEncontradoException(String idRecurso) {
        super("Producto", idRecurso);
    }   
}