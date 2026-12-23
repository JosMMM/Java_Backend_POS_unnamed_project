package com.jmmm.pos_project.shared.exception;

public class ForbiddenException extends RuntimeException {
    
    public ForbiddenException(String mensaje){
        super(mensaje);
    }
}
