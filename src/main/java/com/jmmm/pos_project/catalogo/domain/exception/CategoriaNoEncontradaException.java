package com.jmmm.pos_project.catalogo.domain.exception;

import com.jmmm.pos_project.shared.exception.RecursoNoEncontradoException;

public class CategoriaNoEncontradaException extends RecursoNoEncontradoException {

    public CategoriaNoEncontradaException(String idRecurso) {
        super("Categoria", idRecurso);
    }
}