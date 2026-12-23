package com.jmmm.pos_project.shared.exception;

public class RecursoNoEncontradoException extends RuntimeException {
    
    private final String nombreRecurso;
    private final String idRecurso;

    public RecursoNoEncontradoException(String mensaje){
        super(mensaje);
        this.nombreRecurso = null;
        this.idRecurso = null;
    }

    public RecursoNoEncontradoException(String nombreRecurso, String idRecurso){
        super(nombreRecurso + " no encontrado con el id " + idRecurso);
        this.nombreRecurso = nombreRecurso;
        this.idRecurso = idRecurso;
    }

    public String getNombreRecurso() {
        return nombreRecurso;
    }

    public String getIdRecurso() {
        return idRecurso;
    }
}